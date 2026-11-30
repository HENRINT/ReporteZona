from typing import Literal, Optional
from pydantic import BaseModel, EmailStr, Field


class AuthRequestDto(BaseModel):
    email: EmailStr
    password: str = Field(min_length=4)
    role: Optional[Literal["CIUDADANO", "OPERADOR"]] = "CIUDADANO"


class AuthResponseDto(BaseModel):
    token: str
    email: str
    role: str


class UserMeResponse(BaseModel):
    id: int
    email: str
    name: Optional[str] = None
    role: str


class IncidentDto(BaseModel):
    id: str
    category: Literal["BACHE", "REPARACION", "ACCIDENTE", "OTRO"]
    description: str
    photoUrl: Optional[str] = None
    latitude: Optional[float] = None
    longitude: Optional[float] = None
    status: Literal["PENDIENTE", "EN_PROCESO", "RESUELTO"] = "PENDIENTE"
    timestamp: int


class UpdateStatusDto(BaseModel):
    status: Literal["PENDIENTE", "EN_PROCESO", "RESUELTO"]


class ContactRequestDto(BaseModel):
    name: str = Field(min_length=1, max_length=100)
    email: EmailStr
    message: str = Field(min_length=1)


class DeviceRegisterDto(BaseModel):
    fcmToken: str = Field(min_length=10, max_length=255)
    platform: Literal["ANDROID", "IOS", "WEB"] = "ANDROID"
