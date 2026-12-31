# Carrera Clara para Android

Prototipo independiente para evaluar ofertas en soles de Uber Driver y Cabify Driver. Android 8.1 o superior. El conductor elige Uber, Cabify o ambas y activa la búsqueda de ofertas compatibles. El resultado estima ingresos por kilómetro antes de combustible y otros gastos.

## Probar en el teléfono

1. Instala el APK de prueba y abre Carrera Clara con el vehículo estacionado. Puedes probar el simulador sin conceder permisos. Si tu dispositivo administra o bloquea la instalación de aplicaciones externas, puedes compilar el proyecto desde Android Studio en un equipo de desarrollo.
2. Deja el mínimo en S/ 2,00 y las zonas vacías. En **Filtros**, abre el simulador y pulsa **Evaluar ejemplo**. El ejemplo paga S/ 24 por 12 km totales y cumple. Cambia el pago a S/ 18 y vuelve a evaluar. Debe mostrar S/ 1,50/km, debajo del mínimo.
3. Personaliza el mínimo y, si quieres, un distrito por campo. Pulsa **Guardar filtros** para aplicar esos valores a futuras notificaciones. El simulador usa lo que ves escrito en los campos.
4. Para probar en vivo, activa **Evaluar ofertas**, abre **Ajustes → Lectura de notificaciones** y habilita Carrera Clara en Android. Abre **Avisos de resultados** para habilitar los avisos propios. Para evaluar ofertas basta con uno de los dos accesos de lectura.
5. Revisa **Turno → Última actividad** después de recibir una oferta en cada plataforma. El aviso propio se muestra solo si todos los filtros se cumplen. Conserva el último resultado resumido, la plataforma y la hora para diagnóstico. Puedes pausar la evaluación con el interruptor y revocar la lectura en Ajustes.

## Búsqueda en primer plano y por notificaciones · 0.4

Selecciona **Cabify**, **Uber** o **Ambas**, activa **Evaluar ofertas** y configura tu mínimo en soles y los distritos opcionales. Para trabajar dentro de una app, pulsa **Ajustes → Lectura de pantalla** y activa «Carrera Clara · Tarjetas en pantalla» en Accesibilidad. La lectura de notificaciones sigue siendo opcional e independiente. Android entrega al servicio el texto accesible de las apps de conductor. Los importes y las direcciones se evalúan localmente.

Primero deja la búsqueda en pausa. Abre la plataforma y espera una oferta. Vuelve a **Turno → Última actividad** y comprueba si indica «Tarjeta en pantalla» con el importe por kilómetro. Cuando estés libre, pulsa **Iniciar búsqueda** y vuelve a la plataforma con el teléfono desbloqueado. Para detenerla, regresa a Carrera Clara y pulsa **Detener búsqueda**. Cambiar de plataforma en el selector detiene la sesión actual.

Para las tarjetas de Cabify se reconoce un pago en soles «para ti» y dos tramos en minutos con distancia. Para Uber se busca una sola tarifa en soles y dos tramos. El primer tramo es el recojo. Si el monto usa otra moneda, las distancias son ambiguas o el control de aceptación carece de una etiqueta accesible reconocida, la app no envía la acción. Los formatos se probaron con transcripciones: la compatibilidad de la interfaz de cada versión necesita validación en el teléfono.

Ambos servicios comparten un único intento pendiente. Una confirmación explícita de la misma plataforma de que otro conductor aceptó la oferta permite buscar la siguiente sin intervención. Se reconocen frases como «Otro conductor aceptó el viaje» o «La oferta fue asignada a otro conductor». Desaparecer la tarjeta, una demora o un error de red no prueban la pérdida. En caso dudoso, verifica el estado en la plataforma antes de detener y reiniciar. Una asignación confirmada pausa la búsqueda hasta que vuelvas a estar libre. Si aceptas un viaje por tu cuenta, detén la búsqueda.

## Lectura de las ofertas

El servicio recibe eventos del sistema y comprueba el identificador de la app antes de leer contenido. Solo procesa com.ubercab.driver y com.cabify.driver. Android concede acceso de lectura de notificaciones mediante un permiso general. La app carece de permiso de Internet y de ubicación. No requiere cuentas ni guarda el contenido bruto de las notificaciones de las plataformas. Guarda las preferencias de filtro localmente.

El lector reconoce texto en español con un monto único en soles y distancias identificadas por tramo. Reconoce, por ejemplo, «Recojo: 4 km» y «Viaje: 8 km», o «4 km hasta el pasajero» y «8 km de viaje». Cuando se configura una zona, busca ese texto completo dentro del campo «Origen:» o «Destino:», ignorando mayúsculas y tildes. No deduce el distrito a partir de coordenadas o calles. El ejemplo del simulador es sintético.

Si los datos aparecen únicamente en pantalla, la lectura de tarjetas depende de que Android exponga el texto y el botón. Las notificaciones genéricas o un formato desconocido no bastan para evaluar la oferta. El formato real de las dos apps en Perú requiere validación con avisos recientes. Para adaptar las reglas basta transcribir un aviso de cada plataforma, conservando rótulos, unidades y saltos de línea, con nombres y direcciones sustituidos por ejemplos.

## Tiempo de respuesta

**Turno → Última actividad** muestra el tiempo local del último intento, desde el inicio del evento de Android hasta la llamada para aceptar. El tiempo de entrega del evento y la posterior asignación de Uber o Cabify se producen fuera de esa medición. Si la app está en primer plano, se vuelve a leer la tarjeta antes de pulsar el botón para confirmar que la oferta sigue siendo la misma.

El comparativo reproducible usa tres ofertas sintéticas (dos tarjetas y una notificación), filtros de distrito y una sesión nueva por oferta. Mide el reconocimiento del estado, el cálculo, los filtros y la reserva del intento en una JVM, tras 15.000 iteraciones de calentamiento. Ejecuta `java -Xms128m -Xmx128m -cp clases pe.carreraclara.OfferBenchmark` después de compilar las pruebas de abajo.

## Desarrollo

Abre esta carpeta en Android Studio con JDK 17 y Android SDK 35. El proyecto incluye el wrapper de Gradle 8.9. En Windows ejecuta `gradlew.bat assembleDebug`; en Linux o macOS usa `./gradlew assembleDebug`. El APK de desarrollo queda en `app/build/outputs/apk/debug/`. La primera compilación descarga las dependencias. El APK entregado se compiló con Android Build Tools 35.0.0 y una clave local de prueba. Para instalar una compilación propia sobre esa versión, Android exige la misma firma. Desinstalar la versión previa elimina sus filtros guardados.

- `Evaluator.java` contiene las reglas de extracción de texto y comparación exacta del mínimo antes de redondear.
- `OfferListener.java` recibe, filtra y procesa los eventos y publica los avisos coincidentes.
- `MainActivity.java` implementa la configuración, el simulador y el estado de recepción.
- `pruebas/EvaluatorTest.java` cubre montos límite, decimales, distancias de recojo, zonas y datos ambiguos o ausentes.

Para ejecutar las pruebas desde la carpeta del proyecto con un JDK instalado:

```sh
mkdir clases
javac -encoding UTF-8 -d clases app/src/main/java/pe/carreraclara/Evaluator.java app/src/main/java/pe/carreraclara/NextOffer.java app/src/main/java/pe/carreraclara/OfferCard.java pruebas/*.java
java -cp clases pe.carreraclara.EvaluatorTest
java -cp clases pe.carreraclara.NextOfferTest
java -cp clases pe.carreraclara.OfferCardTest
```
