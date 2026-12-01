from typing import List, Optional

from fastapi import Depends, FastAPI, File, HTTPException, Request, UploadFile, status
from fastapi.middleware.cors import CORSMiddleware
from fastapi.staticfiles import StaticFiles
from sqlalchemy.orm import Session

from auth import create_access_token, get_current_user, get_optional_user, hash_password, require_operador, verify_password
from database import get_db
from models import ContactMessage, Device, Incident, User
from schemas import (
    AuthRequestDto,
    AuthResponseDto,
    ContactRequestDto,
    DeviceRegisterDto,
    IncidentDto,
    UpdateStatusDto,
    UserMeResponse,
)
from services import LOCAL_UPLOAD_DIR, send_push_to_tokens, upload_incident_photo

app = FastAPI(
    title="ReporteZona API",
    description="API REST para ReporteZona con JWT, RBAC, almacenamiento de imágenes y notificaciones FCM",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.mount("/uploads", StaticFiles(directory=str(LOCAL_UPLOAD_DIR)), name="uploads")


def incident_to_dto(inc: Incident) -> IncidentDto:
    return IncidentDto(
        id=inc.id,
        category=inc.category,
        description=inc.description,
        photoUrl=inc.photo_url,
        latitude=float(inc.latitude) if inc.latitude is not None else None,
        longitude=float(inc.longitude) if inc.longitude is not None else None,
        status=inc.status,
        timestamp=inc.timestamp,
    )


@app.get("/", tags=["Health"])
def health_check():
    return {"status": "ok", "service": "ReporteZona API"}


# --- AUTENTICACIÓN Y USUARIOS ---

@app.post("/auth/register", response_model=AuthResponseDto, status_code=status.HTTP_201_CREATED, tags=["Auth"])
def register(payload: AuthRequestDto, db: Session = Depends(get_db)):
    existing = db.query(User).filter(User.email == payload.email).first()
    if existing:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="El correo ya está registrado")

    role = payload.role or "CIUDADANO"
    user = User(
        email=payload.email,
        password_hash=hash_password(payload.password),
        role=role,
    )
    db.add(user)
    db.commit()
    db.refresh(user)

    token = create_access_token(user)
    return AuthResponseDto(token=token, email=user.email, role=user.role)


@app.post("/auth/login", response_model=AuthResponseDto, tags=["Auth"])
def login(payload: AuthRequestDto, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.email == payload.email).first()
    if not user or not verify_password(payload.password, user.password_hash):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Credenciales inválidas")

    token = create_access_token(user)
    return AuthResponseDto(token=token, email=user.email, role=user.role)


@app.get("/users/me", response_model=UserMeResponse, tags=["Users"])
@app.get("/auth/me", response_model=UserMeResponse, include_in_schema=False)
def get_me(current_user: User = Depends(get_current_user)):
    return UserMeResponse(
        id=current_user.id,
        email=current_user.email,
        name=current_user.name,
        role=current_user.role,
    )


# --- INCIDENTES (CRUD + UPLOAD + RBAC) ---

@app.get("/incidents", response_model=List[IncidentDto], tags=["Incidents"])
def list_incidents(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    incidents = db.query(Incident).order_by(Incident.timestamp.desc()).all()
    return [incident_to_dto(i) for i in incidents]


@app.post("/incidents/upload", tags=["Incidents"])
async def upload_photo(
    request: Request,
    file: UploadFile = File(...),
    current_user: User = Depends(get_current_user),
):
    base_url = str(request.base_url)
    photo_url = await upload_incident_photo(file, base_url)
    return {"photoUrl": photo_url}


@app.post("/incidents", response_model=IncidentDto, status_code=status.HTTP_201_CREATED, tags=["Incidents"])
def create_incident(
    payload: IncidentDto,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    existing = db.query(Incident).filter(Incident.id == payload.id).first()
    if existing:
        return incident_to_dto(existing)

    incident = Incident(
        id=payload.id,
        user_id=current_user.id,
        category=payload.category,
        description=payload.description,
        photo_url=payload.photoUrl,
        latitude=payload.latitude,
        longitude=payload.longitude,
        status=payload.status or "PENDIENTE",
        timestamp=payload.timestamp,
    )
    db.add(incident)
    db.commit()
    db.refresh(incident)
    return incident_to_dto(incident)


@app.patch("/incidents/{incident_id}/status", status_code=status.HTTP_204_NO_CONTENT, tags=["Incidents"])
def update_incident_status(
    incident_id: str,
    payload: UpdateStatusDto,
    operador: User = Depends(require_operador),
    db: Session = Depends(get_db),
):
    incident = db.query(Incident).filter(Incident.id == incident_id).first()
    if not incident:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Incidente no encontrado")

    incident.status = payload.status
    db.commit()

    # Notificar al ciudadano dueño del reporte mediante FCM
    active_devices = (
        db.query(Device)
        .filter(Device.user_id == incident.user_id, Device.is_active == True)
        .all()
    )
    tokens = [d.fcm_token for d in active_devices]
    send_push_to_tokens(
        tokens=tokens,
        title="Actualización en tu reporte",
        body=f"Tu reporte ({incident.category}) cambió a estado: {payload.status}",
        incident_id=incident.id,
    )
    return None


@app.delete("/incidents/{incident_id}", status_code=status.HTTP_204_NO_CONTENT, tags=["Incidents"])
def delete_incident(
    incident_id: str,
    operador: User = Depends(require_operador),
    db: Session = Depends(get_db),
):
    incident = db.query(Incident).filter(Incident.id == incident_id).first()
    if not incident:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Incidente no encontrado")

    db.delete(incident)
    db.commit()
    return None


# --- DISPOSITIVOS FCM ---

@app.post("/devices", status_code=status.HTTP_201_CREATED, tags=["Devices"])
def register_device(
    payload: DeviceRegisterDto,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    device = db.query(Device).filter(Device.fcm_token == payload.fcmToken).first()
    if device:
        device.user_id = current_user.id
        device.platform = payload.platform
        device.is_active = True
    else:
        device = Device(
            user_id=current_user.id,
            fcm_token=payload.fcmToken,
            platform=payload.platform,
            is_active=True,
        )
        db.add(device)
    db.commit()
    return {"status": "registered"}


@app.delete("/devices/{fcm_token}", status_code=status.HTTP_204_NO_CONTENT, tags=["Devices"])
def unregister_device(
    fcm_token: str,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    device = (
        db.query(Device)
        .filter(Device.fcm_token == fcm_token, Device.user_id == current_user.id)
        .first()
    )
    if device:
        device.is_active = False
        db.commit()
    return None


# --- CONTÁCTAME ---

@app.post("/contact", status_code=status.HTTP_201_CREATED, tags=["Contact"])
def send_contact(
    payload: ContactRequestDto,
    current_user: Optional[User] = Depends(get_optional_user),
    db: Session = Depends(get_db),
):
    msg = ContactMessage(
        user_id=current_user.id if current_user else None,
        name=payload.name,
        email=payload.email,
        message=payload.message,
    )
    db.add(msg)
    db.commit()
    return {"status": "received"}
