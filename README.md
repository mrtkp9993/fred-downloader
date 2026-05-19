# FRED Downloader

Java Swing desktop app for searching, downloading, viewing, visualizing, and exporting FRED series data to Excel.

## Requirements

- JDK 17 or newer
- Maven 3.9 or newer
- A FRED API key from https://fred.stlouisfed.org/docs/api/api_key.html

## Configure

Create `config/fred.properties` and place FRED API key in it:

```properties
fred.api.key=your_32_character_fred_api_key
```

## Run

```bash
mvn package
java -jar target/fred-downloader-1.0.0.jar
```
