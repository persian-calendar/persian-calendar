# Standalone libraries

Develop calculator, calendar, equinox, praytimes and qr here. Each directory is
an independent Kotlin Multiplatform build with its own Gradle wrapper. The app
uses the same common sources directly. The original repositories remain open
for historical releases and existing JitPack users. Changes here do not sync
back to those repositories.

Each import retains the pinned upstream commit and a second copy of its
history rooted at the library path. Use a merge commit when integrating this
branch so both histories stay reachable. The original README and LICENSE in
each directory describe its origins, usage and attribution.

## Consuming releases

Existing consumers can keep their pinned JitPack versions. A new monorepo
tag does not update a standalone repository's JitPack dependency. After the
first Central release of a library, use its published group and version from
[Maven Central](https://central.sonatype.com/) and keep its artifact name.
For example, replace `com.github.persian-calendar:qr:<old-ref>` with

```kotlin
repositories { mavenCentral() }
dependencies { implementation("<verified-group>:qr:<released-version>") }
```

Use the root artifact in commonMain or JVM projects. Gradle selects the
platform variant. JVM consumers need Java 21. Keep the JitPack repository
if other dependencies still use it.

## Testing locally

From the checkout root, initialize the calendar fixtures if testing calendar.
For example, to stage its JVM and common metadata locally with JDK 21, run

```sh
git submodule update --init libs/calendar/src/test/resources/qamari
cd libs/calendar
./gradlew -I ../publish.init.gradle -Pgroup=io.github.persiancalendar -Pversion=0.0.0-test \
  :jvmTest :publishJvmPublicationToStagingRepository :publishKotlinMultiplatformPublicationToStagingRepository
```

In a separate Gradle JVM project, add `maven { url = uri("/absolute/path/to/libs/calendar/build/staging") }`
before Maven Central and use `io.github.persiancalendar:calendar:0.0.0-test`.
This group is a local example. No Central namespace is assumed.

## Releasing one library

1. [Verify the namespace](https://central.sonatype.org/register/namespace/) and
   publish the signing public key. Configure a protected GitHub environment
   named `maven-central` with release reviewers and restricted deployment tags.
   Set `CENTRAL_GROUP` as an environment variable under Variables. Under Secrets
   set `SIGNING_KEY` (ASCII-armored private key), `SIGNING_PASSWORD`, and
   `CENTRAL_TOKEN` (base64 of the Central Portal user token's username and
   password joined by a colon). Keep credentials out of the checkout.
2. Tag the reviewed monorepo commit with `<library>-v<major>.<minor>.<patch>`,
   for example `qr-v4.1.0`. Push only that tag. The tag supplies the version.
   Each library has an independent release cycle.
3. The [release workflow](../.github/workflows/libraries.yml) runs JVM tests,
   stages all configured targets on macOS, signs the files and uploads them
   for [Central validation](https://central.sonatype.org/publish/publish-portal-api/).
   Review the deployment and publish it in the Portal. Verify the released
   coordinates from a clean consumer before announcing the migration.

## Web demos

[Library Pages](../.github/workflows/pages.yml) builds a single `library-pages`
artifact with a landing page and four apps under `/calculator/`, `/calendar/`,
`/equinox/` and `/qr/`. Extract the artifact and run `python -m http.server 8000`
from its root to test on localhost. Use a fresh browser profile when checking
offline behavior. The pilot branch only uploads previews.

For the later cutover, initialize the `gh-pages` branch of
`persian-calendar/persian-calendar.github.io` and configure Pages to serve
its root. Set `ORG_PAGES_TOKEN` to a fine-grained token with Contents write
access to that repository alone. After integration, enable the repository
variable `PUBLISH_LIBRARY_PAGES=true` and run the workflow on `main`.
It replaces the landing page and the four app directories. Keep the existing
project sites active until the replacement has been validated.
