import os
import uuid
from pathlib import Path
from typing import List

import boto3
import firebase_admin
from dotenv import load_dotenv
from fastapi import UploadFile
from firebase_admin import credentials, messaging
from database import SessionLocal
from models import Device

load_dotenv()

AWS_S3_BUCKET = os.getenv("AWS_S3_BUCKET", "").strip()
AWS_REGION = os.getenv("AWS_REGION", "us-east-1").strip()
FIREBASE_CREDENTIALS_PATH = os.getenv("FIREBASE_CREDENTIALS_PATH", "").strip()

LOCAL_UPLOAD_DIR = Path("/home/ubuntu/reportezona-api/uploads")
LOCAL_UPLOAD_DIR.mkdir(parents=True, exist_ok=True)

firebase_ready = False
if FIREBASE_CREDENTIALS_PATH and os.path.exists(FIREBASE_CREDENTIALS_PATH):
    try:
        if not firebase_admin._apps:
            cred = credentials.Certificate(FIREBASE_CREDENTIALS_PATH)
            firebase_admin.initialize_app(cred)
        firebase_ready = True
    except Exception as e:
        print(f"[WARN] No se pudo inicializar Firebase Admin: {e}")


async def upload_incident_photo(file: UploadFile, base_url: str) -> str:
    ext = Path(file.filename or "photo.jpg").suffix or ".jpg"
    filename = f"{uuid.uuid4()}{ext}"
    content = await file.read()

    if AWS_S3_BUCKET and os.getenv("AWS_ACCESS_KEY_ID"):
        s3 = boto3.client(
            "s3",
            region_name=AWS_REGION,
            aws_access_key_id=os.getenv("AWS_ACCESS_KEY_ID"),
            aws_secret_access_key=os.getenv("AWS_SECRET_ACCESS_KEY"),
        )
        key = f"incidents/{filename}"
        s3.put_object(
            Bucket=AWS_S3_BUCKET,
            Key=key,
            Body=content,
            ContentType=file.content_type or "image/jpeg",
        )
        return f"https://{AWS_S3_BUCKET}.s3.{AWS_REGION}.amazonaws.com/{key}"

    local_path = LOCAL_UPLOAD_DIR / filename
    local_path.write_bytes(content)
    return f"{base_url.rstrip('/')}/uploads/{filename}"


def send_push_to_tokens(tokens: List[str], title: str, body: str, incident_id: str) -> None:
    if not firebase_ready or not tokens:
        return

    db = SessionLocal()
    try:
        for token in tokens:
            try:
                msg = messaging.Message(
                    notification=messaging.Notification(title=title, body=body),
                    data={"incidentId": incident_id},
                    android=messaging.AndroidConfig(
                        priority="high",
                        notification=messaging.AndroidNotification(
                            channel_id="reportezona_updates",
                            priority="high",
                            default_sound=True,
                            default_vibrate_timings=True,
                        ),
                    ),
                    token=token,
                )
                messaging.send(msg)
                print(f"[FCM] Enviado OK a {token[:12]}...")
            except Exception as e:
                err_str = str(e)
                print(f"[WARN] Error enviando notificación FCM a {token[:12]}...: {err_str}")
                if "NotRegistered" in err_str or "Unregistered" in err_str or "InvalidArgument" in err_str or "entity was not found" in err_str:
                    device = db.query(Device).filter(Device.fcm_token == token).first()
                    if device:
                        device.is_active = False
                        db.commit()
                        print(f"[INFO] Token FCM desactivado por inactividad/muerte: {token[:12]}...")
    finally:
        db.close()
