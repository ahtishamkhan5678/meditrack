# Setup Instructions

> Owner: Vagdevi. TODO: fill in each step and add screenshots to `docs/screenshots/`.

## 1. Install the JDK
- TODO: download link, version used, installer steps
- ![JDK install](screenshots/jdk-install.png)

## 2. Configure `JAVA_HOME` and `PATH`
- TODO: macOS/Linux (`~/.zshrc`) and Windows steps

## 3. Verify the installation
```bash
java -version
javac -version
```
- ![java -version output](screenshots/java-version.png)

## 4. JDK vs JRE vs JVM
- TODO: short explanation

## 5. Clone, build and run MediTrack
```bash
git clone <repo-url>
cd meditrack
mvn clean package
java -jar target/meditrack-1.0-SNAPSHOT.jar
```
- ![MediTrack running](screenshots/app-running.png)
