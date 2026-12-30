# Carrera Clara para Android

Prototipo independiente para evaluar ofertas en soles de Uber Driver y Cabify Driver. Android 8.1 o superior. El conductor puede activar un intento automático para la próxima oferta compatible. El resultado estima ingresos por kilómetro antes de combustible y otros gastos.

## Probar en el teléfono

1. Instala el APK de prueba y abre Carrera Clara con el vehículo estacionado. Puedes probar el simulador sin conceder permisos. Si tu dispositivo administra o bloquea la instalación de aplicaciones externas, puedes compilar el proyecto desde Android Studio en un equipo de desarrollo.
2. Deja el mínimo en S/ 2,00 y las zonas vacías. Pulsa **Evaluar con estos filtros**. El ejemplo paga S/ 24 por 12 km totales y cumple. Cambia el pago a S/ 18 y vuelve a evaluar. Debe mostrar S/ 1,50/km, debajo del mínimo.
3. Personaliza el mínimo y, si quieres, un distrito por campo. Pulsa **Guardar filtros** para aplicar esos valores a futuras notificaciones. El simulador usa lo que ves escrito en los campos.
4. Para probar en vivo, activa **Evaluar notificaciones**, abre **Configurar acceso de lectura** y habilita Carrera Clara en Android. Abre **Configurar avisos de resultados** para habilitar los avisos propios. Los tres estados deben aparecer activos o permitidos.
5. Revisa **Último aviso** después de recibir una oferta en cada plataforma. El aviso propio se muestra solo si todos los filtros se cumplen. Conserva el último resultado resumido, la plataforma y la hora para diagnóstico. Puedes pausar la evaluación con el interruptor y revocar la lectura en Ajustes.

## Aceptación automática en la versión 0.2

1. Con **Evaluar notificaciones** activo y acceso de lectura concedido, comprueba **Último aviso** después de una oferta. Indica si la notificación traía una acción de aceptación compatible. Puedes hacer esta comprobación con la aceptación en pausa.
2. Cuando estés libre, pulsa **Aceptar la próxima coincidencia**. La app guarda los filtros de los campos actuales. Mantén el teléfono desbloqueado. Puedes desactivar la espera en la misma pantalla.
3. Ante una oferta nueva que cumpla todos los filtros y tenga un único botón compatible emitido por la plataforma, la app envía esa acción de Android y pausa la aceptación en ambas plataformas antes de procesar otra oferta. Verifica en la app de origen si te asignaron el viaje. Cuando vuelvas a estar libre, puedes activar otro intento.
4. Si aceptas un viaje manualmente o mediante otra herramienta, desactiva la espera: Carrera Clara desconoce el estado de esos viajes. Evita combinar el modo con otra aceptación automática. La espera también termina al desconectar el servicio o reiniciar su proceso.

Se admiten las etiquetas Aceptar, Aceptar viaje, Aceptar solicitud y Aceptar carrera. Un aviso incompleto, un botón visible solo dentro de la app o una acción que requiere autenticación no permiten el envío. Para comprobar compatibilidad en Perú falta validar notificaciones reales por plataforma y versión. Una acción enviada puede caducar o perder la asignación frente a otra solicitud.

## Lectura de las ofertas

El servicio recibe eventos del sistema y comprueba el identificador de la app antes de leer contenido. Solo procesa com.ubercab.driver y com.cabify.driver. Android concede acceso de lectura de notificaciones mediante un permiso general. La app carece de permiso de Internet y de ubicación. No requiere cuentas ni guarda el contenido bruto de las notificaciones de las plataformas. Guarda las preferencias de filtro localmente.

El lector reconoce texto en español con un monto único en soles y distancias identificadas por tramo. Reconoce, por ejemplo, «Recojo: 4 km» y «Viaje: 8 km», o «4 km hasta el pasajero» y «8 km de viaje». Cuando se configura una zona, busca ese texto completo dentro del campo «Origen:» o «Destino:», ignorando mayúsculas y tildes. No deduce el distrito a partir de coordenadas o calles. El ejemplo del simulador es sintético.

Las apps pueden mostrar la tarifa y el recorrido únicamente en su pantalla, enviar notificaciones genéricas o cambiar sus formatos. En esos casos la evaluación automática queda pendiente o la oferta no se detecta. El formato real de las dos apps en Perú requiere validación con avisos recientes. Para adaptar las reglas basta transcribir un aviso de cada plataforma, conservando rótulos, unidades y saltos de línea, con nombres y direcciones sustituidos por ejemplos.

## Desarrollo

Abre esta carpeta en Android Studio con JDK 17 y Android SDK 35. El proyecto incluye el wrapper de Gradle 8.9. En Windows ejecuta `gradlew.bat assembleDebug`; en Linux o macOS usa `./gradlew assembleDebug`. El APK de desarrollo queda en `app/build/outputs/apk/debug/`. La primera compilación descarga las dependencias. El APK entregado se compiló con Android Build Tools 35.0.0 y una clave local de prueba. Para instalar una compilación propia sobre esa versión, Android exige la misma firma. Desinstalar la versión previa elimina sus filtros guardados.

- `Evaluator.java` contiene las reglas de extracción de texto y comparación exacta del mínimo antes de redondear.
- `OfferListener.java` recibe, filtra y procesa los eventos y publica los avisos coincidentes.
- `MainActivity.java` implementa la configuración, el simulador y el estado de recepción.
- `pruebas/EvaluatorTest.java` cubre montos límite, decimales, distancias de recojo, zonas y datos ambiguos o ausentes.

Para ejecutar las pruebas desde la carpeta del proyecto con un JDK instalado:

```sh
mkdir clases
javac -encoding UTF-8 -d clases app/src/main/java/pe/carreraclara/Evaluator.java app/src/main/java/pe/carreraclara/NextOffer.java pruebas/EvaluatorTest.java pruebas/NextOfferTest.java
java -cp clases pe.carreraclara.EvaluatorTest
java -cp clases pe.carreraclara.NextOfferTest
```
