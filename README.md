<p align="center">
  <img src="src/main/resources/com/archivo/img/icono_128.png" alt="Logo de archivo" width="110">
</p>

<h1 align="center">archivo</h1>

<p align="center">
  Convertidor de escritorio para <b>imágenes</b>, <b>documentos</b> y <b>hojas de cálculo</b>.<br>
  Arrastra tus archivos, elige el formato y listo.
</p>

<p align="center">
  <img alt="Java" src="https://img.shields.io/badge/Java-21%2B-B5112A?logo=openjdk&logoColor=white">
  <img alt="Maven" src="https://img.shields.io/badge/Maven-NetBeans-1E1E20?logo=apachemaven&logoColor=white">
  <img alt="Plataforma" src="https://img.shields.io/badge/Windows-app%20de%20escritorio-22A05A?logo=windows&logoColor=white">
</p>

<p align="center">
  <a href="https://github.com/alejandrogonzalezchavez742-cyber/Archivo/releases/latest/download/archivo-1.0-windows.zip">
    <img alt="Descargar para Windows" src="https://img.shields.io/badge/Descargar-Windows%20(.exe)-22A05A?style=for-the-badge&logo=windows&logoColor=white">
  </a>
</p>

---

## Descargar

1. Descarga **[archivo-1.0-windows.zip](https://github.com/alejandrogonzalezchavez742-cyber/Archivo/releases/latest/download/archivo-1.0-windows.zip)** (≈ 50 MB) desde [Releases](https://github.com/alejandrogonzalezchavez742-cyber/Archivo/releases).
2. Descomprímelo donde quieras.
3. Abre la carpeta `archivo` y ejecuta **`archivo.exe`**.

No necesitas instalar Java: la app trae el suyo. Requiere Windows 10/11 de 64 bits.

> Mantén juntos `archivo.exe` y las carpetas `app` y `runtime`; el .exe no funciona solo.
> Si Windows SmartScreen muestra un aviso, elige *Más información → Ejecutar de todas formas* (la app no está firmada).

## Capturas

| Inicio | Archivos cargados | Conversión terminada |
|:---:|:---:|:---:|
| ![Pantalla de inicio](docs/capturas/1-inicio.png) | ![Archivos cargados](docs/capturas/2-archivos.png) | ![Conversión terminada](docs/capturas/3-convertido.png) |

## Qué puede convertir

| Desde | Hacia |
|---|---|
| **Imágenes** — PNG, JPG, BMP, GIF, TIFF, WEBP | PNG, JPG, BMP, GIF, TIFF, PDF, Word |
| **PDF** | PNG / JPG (una imagen por página), TIFF multipágina, Word, Texto |
| **Word** — DOCX, DOC | PDF, Texto, PNG, JPG (DOC → DOCX) |
| **Texto** — TXT, MD | PDF, Word, PNG, JPG |
| **Hojas** — XLSX, XLS, CSV | CSV (una por hoja), Excel, PDF, Word (como tabla), PNG, JPG |
| **Office** — PPTX, ODT, ODS, ODP, RTF | PDF, PNG, JPG *(requiere LibreOffice)* |

### Funciones

- **Arrastrar y soltar** archivos o carpetas completas.
- Muestra **todos los formatos disponibles**; los archivos que no admiten el elegido se omiten y se avisa.
- **Unir varios archivos en un solo PDF** (imágenes, PDFs, textos…).
- **PDF → Word**: las páginas escaneadas (sin texto) se insertan como imagen.
- Ajustes según el caso: **calidad JPG** y **resolución** al pasar PDF a imagen.
- Nunca sobrescribe: si existe, guarda como `nombre (1).ext`.
- Diseño adaptable para **laptops** y pantallas con escala de Windows al 125–150 %.
- Atajos: <kbd>Ctrl</kbd>+<kbd>O</kbd> agregar · <kbd>Supr</kbd> quitar.

> **Modo básico vs. LibreOffice:** sin LibreOffice, Word/Excel → PDF conservan solo el texto.
> Si [LibreOffice](https://es.libreoffice.org/) está instalado, la app lo detecta sola y conserva el formato completo
> (y habilita PowerPoint, ODT y RTF).

## Ejecutar desde NetBeans

1. Requisitos: **JDK 21 o superior** y **Apache NetBeans** (trae Maven incluido).
2. *File → Open Project* y elige esta carpeta.
3. Pulsa **Run** (<kbd>F6</kbd>). La primera vez se descargan las dependencias.

Desde terminal:

```bash
mvn package
java -jar target/archivo-1.0.jar
```

## Instalar como aplicación de escritorio (Windows)

```powershell
powershell -ExecutionPolicy Bypass -File empaquetado\instalar.ps1
```

El script compila, empaqueta con `jpackage` (incluye su propio Java, no necesita JDK instalado),
lo instala en `%LOCALAPPDATA%\Programs\archivo` y crea un acceso directo en el **menú Inicio**,
así aparece al buscar **"archivo"** en Windows.

> Ajusta en el script las rutas `$jdk` y `$mvn` si tu JDK o NetBeans están en otra ubicación.

## Estructura

```
src/main/java/com/archivo/
├── Archivo.java                 # punto de entrada
├── conversion/
│   ├── Conversor.java           # motor de conversión
│   ├── Formato.java             # formatos y destinos posibles
│   ├── EscritorPdfTexto.java    # texto → PDF con ajuste de línea
│   ├── Csv.java                 # lectura/escritura CSV
│   └── Opciones.java
└── ui/
    ├── VentanaPrincipal.java    # ventana principal
    ├── Tema.java                # colores y estilo
    ├── Tarjeta.java, ZonaVacia.java, FilaArchivo.java
empaquetado/
├── instalar.ps1                 # crea la app de escritorio
└── archivo.ico
```

## Tecnologías

- [Apache PDFBox](https://pdfbox.apache.org/): leer, crear, renderizar y unir PDF.
- [Apache POI](https://poi.apache.org/): Word y Excel.
- [TwelveMonkeys ImageIO](https://github.com/haraldk/TwelveMonkeys): lectura de WebP.
- [FlatLaf](https://www.formdev.com/flatlaf/): aspecto moderno para Swing.
