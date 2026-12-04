# INSTALADOR ORVEX — proyecto Android independiente

**Paquete:** `com.orvex.instalador`  
**Versión:** `1.0.0`  
**Min SDK:** 23  
**Compile/Target SDK:** 35  
**Java:** 17

Este repositorio es independiente del proyecto de ORVEX 1.7.8 (`com.leaden2.app`).

## Qué incluye esta primera entrega

- Pantalla propia de INSTALADOR ORVEX.
- Entrada de licencia de seis dígitos.
- Comunicación HTTPS con:
  - `POST /api/activation/challenge`
  - `POST /api/activation/complete`
- Generación de clave ECDSA P-256 dentro de Android Keystore.
- La clave privada no se exporta ni se envía al servidor.
- Firma del mensaje de activación:
  `ORVEX-ACTIVATION:<challenge_id>:<nonce_binario>`
  usando `SHA256withECDSA`.
- No permite tráfico HTTP sin cifrar.

## Límite funcional conocido — no publicar todavía

Esta primera entrega implementa la pantalla y el protocolo de activación descrito por el backend. **Todavía no descarga ni instala ORVEX 1.7.8.**

El backend necesita completar el hito de autorización de descarga mediante tokens temporales. El APK ORVEX 1.7.8 debe seguir privado en el VPS y no debe exponerse como archivo estático público. No se ha añadido una URL directa que permita saltarse la licencia.

Una vez implementado y probado el endpoint de emisión/consumo de tokens, se integrará aquí la descarga autenticada y el flujo de instalación de Android. Android solicitará la confirmación del usuario para instalar el APK.

## Compilación con GitHub Actions

1. Crea un repositorio **privado** llamado `INSTALADOR-ORVEX`.
2. Descomprime este ZIP y sube el contenido completo a la raíz del repositorio.
3. Confirma que `.github/workflows/build.yml` esté en esa ruta exacta.
4. Haz commit y push a la rama `main`.
5. Abre la pestaña **Actions** en GitHub.
6. Ejecuta **Build INSTALADOR ORVEX** o espera al workflow automático.
7. Cuando termine, descarga el artefacto `instalador-orvex-debug`.

El APK debug tendrá el identificador `com.orvex.instalador.debug` por el sufijo de depuración. Antes de distribución final se debe generar un APK release firmado con una clave de firma protegida en GitHub Secrets. No se debe distribuir el APK debug como versión pública.

## Importante sobre la vinculación permanente

La clave del dispositivo se guarda en Android Keystore. Si el usuario desinstala la aplicación, Android puede eliminar esa clave. El backend mantiene la licencia consumida y vinculada a la huella anterior. La reinstalación no libera la licencia; cualquier recuperación debe seguir el proceso administrativo autorizado, que se implementará por separado.

## Próximos pasos antes de publicar

1. Verificar el workflow y compilar.
2. Completar endpoints de tokens temporales en el backend.
3. Integrar descarga autenticada de `orvex-1.7.8.apk`.
4. Implementar el inicio del instalador de paquetes Android.
5. Probar activación, replay, licencia ya consumida, descarga autorizada, cancelación y reinstalación.
6. Preparar firma release y publicar solo después de superar las pruebas.
