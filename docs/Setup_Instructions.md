# Setup Instructions

MediTrack needs **JDK 17 or newer**. It was developed on JDK 24.0.1 (macOS, Apple silicon) and is compiled for Java 17. Maven 3.9+ is recommended but optional.

## 1. JDK, JRE and JVM

| | What it is | Contains |
|---|---|---|
| **JVM** | The virtual machine that runs bytecode | Class loader, runtime memory, execution engine |
| **JRE** | What you need to *run* Java programs | JVM + standard library |
| **JDK** | What you need to *write* Java programs | JRE + `javac`, `jar`, `javadoc`, `javap`, … |

Install the **JDK**. Since Java 11, Oracle no longer ships a separate JRE.

## 2. Install the JDK

**macOS**: download the `.dmg` from <https://www.oracle.com/java/technologies/downloads/> (choose *ARM64* for Apple silicon, *x64* for Intel) and run the installer, or use Homebrew:

```bash
brew install --cask temurin
```

**Windows**: download and run the *x64 Installer* from the same page, or:

```powershell
winget install EclipseAdoptium.Temurin.21.JDK
```

**Linux (Debian/Ubuntu)**:

```bash
sudo apt update && sudo apt install openjdk-17-jdk
```

## 3. Set `JAVA_HOME` and `PATH`

`JAVA_HOME` tells tools such as Maven which JDK to use.

**macOS** (zsh):

```bash
echo 'export JAVA_HOME=$(/usr/libexec/java_home)' >> ~/.zshrc
echo 'export PATH="$JAVA_HOME/bin:$PATH"' >> ~/.zshrc
source ~/.zshrc
```

**Linux** (bash): find the folder with `readlink -f $(which javac)`, then add it (without `/bin/javac`) to `~/.bashrc` in the same way.

**Windows**: *Settings → System → About → Advanced system settings → Environment Variables*. Add `JAVA_HOME` = `C:\Program Files\Java\jdk-<version>`, then add `%JAVA_HOME%\bin` to `Path`. Open a new terminal afterwards.

## 4. Verify the installation

```bash
java -version
javac -version
mvn -version
```

![Output of the version commands](screenshots/java-version.png)

## 5. Get the code and build it

```bash
git clone https://github.com/ahtishamkhan5678/meditrack.git
cd meditrack
mvn clean package
java -cp target/classes com.airtribe.meditrack.test.TestRunner
```

![Build and test run](screenshots/build-and-tests.png)

Without Maven (macOS/Linux):

```bash
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
java -cp out com.airtribe.meditrack.test.TestRunner
```

## 6. Run MediTrack

```bash
java -jar target/meditrack-1.0-SNAPSHOT.jar --demo       # sample data, good for a first look
java -jar target/meditrack-1.0-SNAPSHOT.jar              # start empty
java -jar target/meditrack-1.0-SNAPSHOT.jar --loadData   # load what was saved earlier
```

![MediTrack main menu with demo data](screenshots/app-running.png)

## 7. Run it from IntelliJ IDEA

1. *File → Open* and choose the project folder; IntelliJ detects `pom.xml`.
2. *File → Project Structure → Project → SDK*: choose JDK 17 or newer.
3. Open `Main.java` and click the green arrow. Add `--demo` or `--loadData` under *Run → Edit Configurations → Program arguments*.

## Troubleshooting

| Problem | Fix |
|---|---|
| `command not found: java` | `PATH` does not include the JDK's `bin` folder (step 3); open a new terminal |
| `UnsupportedClassVersionError` | The installed Java is older than 17 |
| `release version 17 not supported` | Maven is using an old JDK; check `JAVA_HOME` with `mvn -version` |
| `--loadData` says there is no saved data | Data is read from `data/` in the folder you run the command from; save once first |
