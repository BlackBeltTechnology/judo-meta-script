# JUDO Meta Script

This project contains the Script meta model for the JUDO platform.

It acts as an Eclipse plugin with features and sites, and can be used standalone and in standard OSGi (without Eclipse).

## Modules

- **targetdefinition** - Eclipse target definition defines the P2 repositories for all required MANIFEST features.
  The JUDO update sites are version-based, so each version has its own update site. This causes versions to be coded in the URL.
  The target definition in Tycho is loaded as an extension, which means there is no way to replace versions before Tycho is activated.
  For that reason, a profile is created which can replace the versions with the dependency versions defined in parent.
  To run version update:
  ```bash
  mvn clean install -P update-target-versions -f targetdefinition/pom.xml
  ```

- **model** - Eclipse plugin. It contains the model and Ecore-generated Java classes.
  Builder and Helpers added with MWE2 workflow.
  **Validation:** Both EVL and Java-based validation are supported. See [docs/validation/](docs/validation/) for details.

- **model-test** - Test module with unit tests including parameterized dual validation tests (EVL and Java).

- **osgi** - OSGi bundle. It repackages model and adds extra information/services for use in transformation pipelines on other platforms.

- **feature** - Eclipse feature repository - to be able to use for Eclipse installation.

- **site** - Eclipse Update Site - all built versions compiled as an update site.
  The site definitions contain the required referenced repositories which contain required plugins.
  The JUDO update sites are version-based, so each version has its own update site. This causes versions to be coded in the URL.
  The category definition in Tycho is loaded as an extension, which means there is no way to replace versions before Tycho is activated.
  For that reason, a profile is created which can replace the versions with the dependency versions defined in parent.
  To run version update:
  ```bash
  mvn clean install -P update-category-versions -f site/pom.xml
  ```

## Version Policy

Two worlds collide in this project. Maven and Eclipse have different views about versions. While Maven uses SNAPSHOT versions, Eclipse uses `.qualifier` in the qualifier part of semantic version.

This means: `1.0.0.qualifier` is equivalent to Maven `1.0.0-SNAPSHOT`.

To address this, the Tycho versions plugin is used to replace qualifier and Maven versions for a technical version in every build.

## CI Build

All built artifacts are tagged in git:

https://github.com/BlackBeltTechnology/judo-meta-script/releases

You can download the ZIP release of site and add to Eclipse, or you can add to your Eclipse via "Install new software" using the URL from P2 Update site of the required version.

All commits are built by Wercker:

https://app.wercker.com/BlackbeltTechnology/judo-meta-script/runs

When a commit arrives, the base part of version is used along with the current branch name and commit number. This helps determine which branch was used for the build.

For example:

When the version in the pom.xml is **1.0.1-SNAPSHOT** and the branch name is develop and it is the 40th commit on the branch, the version number will be **1.0.1.develop_40**

The CI sets the pom versions and Eclipse versions before the build.

## Installation

The Eclipse P2 site can be installed via "Install new software" and adding the URL of the site listed on GitHub or the uncompressed ZIP folder. It contains the metamodel and UI provided for the default editor.

## Compilation

### Import Project in Eclipse

The following plugins have to be installed to work:
- m2e
- Epsilon
- Modeling tools

Or you can use the prebuilt JUDO Eclipse.

### Compilation in Maven

To compile the project in Maven, the minimum required Maven version is 3.5.4.

```bash
mvn clean install
```

If Maven is not installed, the Maven wrapper can be used:

```bash
./mvnw clean install
```

Maven uses Tycho to make the Eclipse build.

### Maven Settings

There are references to non-public artifacts, so the BlackBelt Nexus repository must be defined. The recommended way to achieve this:

```xml
<servers>
    <server>
        <id>blackbelt-nexus-mirror</id>
        <username>${env.BLACKBELT_NEXUS_USERNAME}</username>
        <password>${env.BLACKBELT_NEXUS_PASSWORD}</password>
    </server>
</servers>

<mirrors>
    <mirror>
        <id>blackbelt-nexus-mirror</id>
        <name>blackbelt-nexus-mirror</name>
        <url>https://nexus.blackbelt.cloud/repository/maven</url>
        <mirrorOf>central</mirrorOf>
    </mirror>
</mirrors>
```

### Maven Profiles

For CI and release functions there are predefined profiles. They are activated in the phases of a build. The following profiles can be activated:

- **modules** - Activated by default. Contains all submodules which are part of this project. When disabled, Maven can run only in parent. (For example, release-p2-blackbelt and release-github profiles)

- **sign-artifacts** - When activated, GPG signs all artifacts.
  To work, the following server must be set in Maven's settings.xml:
  ```xml
  <server>
      <id>[GPG_KEYNAME]</id>
      <passphrase>[GPG_PASSPHRASE]</passphrase>
  </server>
  ```

- **release-dummy** - For test deploy; deploys artifacts in the /tmp directory.

- **release-blackbelt** - Releases Maven artifacts to blackbelt-nexus-distribution (https://nexus.blackbelt.cloud/repository/maven-judo-release/)
  The credentials must be defined in settings.xml:
  ```xml
  <server>
      <id>blackbelt-nexus-distribution</id>
      <username>${BLACKBELT_NEXUS_USERNAME}</username>
      <password>${BLACKBELT_NEXUS_PASSWORD}</password>
  </server>
  ```

- **release_central** - Release to central repository. Requires sign-artifact profile and keys for central release set:
  ```xml
  <server>
      <id>ossrh</id>
      <username>${SONATYPE_USERNAME}</username>
      <password>${SONATYPE_PASSWORD}</password>
  </server>

  <profile>
      <id>ossrh</id>
      <activation>
          <activeByDefault>true</activeByDefault>
      </activation>
      <properties>
          <gpg.keyname>${GPG_KEYNAME}</gpg.keyname>
          <gpg.executable>${GPG_EXECUTABLE}</gpg.executable>
          <gpg.passphrase>${GPG_PASSPHRASE}</gpg.passphrase>
      </properties>
  </profile>
  ```

### Code Generation in Eclipse

To run code generation inside Eclipse, run as MWE2 Workflow:
`hu.blackbelt.judo.meta.script.model` project `src/workflow/generateModel.mwe2`

XTend, XText, MWE and MWE2 features must be installed.

## Generate PGP Keys

In this example we will use Docker to keep our system clean. Official Sonatype documentation is here: https://central.sonatype.org/pages/working-with-pgp-signatures.html

```bash
docker run -it maven:3.5.4-jdk-8 /bin/bash
```

Generating keys is an interactive command where your details must be defined. Later `<NAME>` and `<EMAIL>` will be used as given.

```bash
root@432f6837323b:/# gpg --gen-key
```

To check keys:

```bash
root@432f6837323b:/# gpg --list-keys
```

Add keys to a PGP keyserver. In our example Ubuntu's keyserver is used, but you can use any from: https://sks-keyservers.net/status/

```bash
root@432f6837323b:/# gpg --keyserver hkp://keyserver.ubuntu.com --send-keys <FINGERPRINT>
```

Export Secret Key - The returned string will be used as `$GPG_KEYS_SECRETKEYS` in our build:

```bash
root@432f6837323b:/# gpg -a --export-secret-keys <EMAIL> | base64 -w 0
```

Export Owner Trust Key - The returned string will be used as `$KEYS_OWNERTRUST` in our build:

```bash
root@432f6837323b:/# gpg --export-ownertrust | base64 -w 0
```

## Import PGP Keys

GnuPG version >= 2.1 utils must be installed. Sometimes the curses-based Pinentry does not work. The most common reason for this is that the environment variable `GPG_TTY` has not been set correctly. Make sure it has been set to a real tty device and not just to '/dev/tty'; i.e. `GPG_TTY=tty` is plainly wrong; what you want is `GPG_TTY=\`tty\`` — note the back ticks. Also make sure that this environment variable gets exported; you should follow up the setting with an `export GPG_TTY` (assuming a Bourne style shell). Even for GUI-based Pinentries, you should have set GPG_TTY.

```bash
export GPG_TTY=$(tty)
echo "$GPG_KEYS_SECRETKEYS" | base64 --decode | gpg --import --batch
echo "$KEYS_OWNERTRUST" | base64 --decode | gpg --import-ownertrust
```

## Release

The release is made by CI. Normally every commit creates a version based on the name of the branch. If a version is OK to release, there is a Wercker step to RELEASE. It will create the version without SNAPSHOT and build it. After that, it increases the minor number. While a release is running, all commits must be forbidden.

## Troubleshooting

### Run JUnit Tests in Eclipse

There is a problem with Eclipse and Tycho. The classpath does not contain JUnit.

```xml
<classpathentry kind="con" path="org.eclipse.jdt.junit.JUNIT_CONTAINER/5"/>
```

Now Required-Bundle is added to Manifest, which is not the Tycho-recommended way.

https://bugs.eclipse.org/bugs/show_bug.cgi?id=534587

### Problem with Lombok

Tycho does not support Lombok generation directly as mentioned in https://github.com/rzwitserloot/lombok/issues/285. This will be fixed in a later version. For now, Lombok is not used in Eclipse projects; all code is generated.

### Problems with Tycho

Tycho 1.4.0 or below version does not handle repository references inside site definition, so all the referenced plugin sites have to be added manually.
https://bugs.eclipse.org/bugs/show_bug.cgi?id=453708
