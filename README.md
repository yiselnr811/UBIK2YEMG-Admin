# UBIK2YEMG Admin

APK Android interna para enviar y consultar productos a través de la API REST de UBIK2YEMG.

## Requisitos del backend
- HTTPS
- `GET /api/productos` responde con JSON array de productos.
- `POST /api/productos` recibe campos `nombre`, `precio`, `categoria`, `tipo_medicamento`, `en_oferta`, `disponible`.
- `DELETE /api/productos/{id}` elimina por id.
- La API acepta header `x-api-key`.
- El objeto del GET debe incluir un campo `id` string. Si MongoDB responde `_id` en vez de `id`, adaptar el modelo Gson.

## Crear en Termux sin SDK
```sh
pkg install git
mkdir -p ~/UBIK2YEMG-Admin
cd ~/UBIK2YEMG-Admin
# Extrae el ZIP de este proyecto aquí, o copia sus archivos.
git init
git branch -M main
git add .
git commit -m "Initial UBIK2YEMG Admin Android app"
git remote add origin https://github.com/USUARIO/REPO.git
git push -u origin main
```
No ejecutar Gradle build en Termux. La compilación se hace en GitHub Actions.

## Descargar APK
GitHub → repositorio → Actions → workflow Android CI → ejecución verde → Artifacts → `ubik2yemg-apk`.

## Firma
`assembleDebug` genera APK firmada con la clave debug automáticamente, apropiada para pruebas internas. Para distribución duradera a administradores, configurar una keystore privada en GitHub Secrets y una variante release. Nunca subir keystore ni contraseñas al repositorio.

## Seguridad
No compartir API Key administrativa entre muchos usuarios si se necesita auditoría. Usar HTTPS; no activar tráfico HTTP cleartext. SharedPreferences se usa aquí por el requisito de configuración, pero no es almacenamiento cifrado.
