#!/usr/bin/env bash
# JVM suites for Kivo's pure logic (the former DOM suites were ported to these
# in the 1.0 native rewrite). RemoteApkTest and GithubSmoke are parameterized
# network/APK probes and are NOT part of the standard green set.
set -euo pipefail
cd "$(dirname "$0")/.."
S=app/src/main/java/app/kivo/store
OUT="${KIVO_TEST_OUT:-/tmp/kivo-tests}"
JSON_JAR="${ORG_JSON_JAR:-/tmp/org.json.jar}"
if [ ! -f "$JSON_JAR" ]; then
  curl -sL --max-time 60 -o "$JSON_JAR" https://repo1.maven.org/maven2/org/json/json/20240303/json-20240303.jar
fi
mkdir -p "$OUT"
javac -cp "$JSON_JAR" -d "$OUT" \
  $S/KivoVersion.java $S/Versions.java $S/UpdatePolicy.java $S/CatalogSchedule.java \
  $S/DownloadReason.java $S/InstallQueue.java $S/AbiNames.java \
  $S/DownloadLifecycle.java $S/DownloadInstallPolicy.java $S/InstalledPackages.java \
  $S/SearchEngine.java $S/PermissionInfo.java $S/Sentinel.java $S/BackupData.java \
  $S/OAuthProtocol.java $S/GithubClient.java $S/RemoteApk.java \
  $S/TranslationText.java $S/ReviewPolicy.java $S/ReviewEligibility.java \
  tests/SelectedVersionTest.java tests/CatalogScheduleTest.java tests/DownloadReasonTest.java \
  tests/InstallQueueTest.java tests/AbiNamesTest.java tests/DownloadLifecycleTest.java \
  tests/VersionsTest.java tests/DownloadInstallPolicyTest.java tests/InstalledPackagesTest.java \
  tests/SearchEngineTest.java tests/PermissionInfoTest.java tests/SentinelBackupTest.java \
  tests/OAuthProtocolTest.java tests/GithubClientTest.java tests/TranslationReviewsTest.java \
  tests/UpdatesReviewsTest.java tests/PublicGithubTest.java
for t in SelectedVersionTest CatalogScheduleTest DownloadReasonTest InstallQueueTest AbiNamesTest \
         DownloadLifecycleTest VersionsTest DownloadInstallPolicyTest InstalledPackagesTest \
         SearchEngineTest PermissionInfoTest SentinelBackupTest \
         OAuthProtocolTest GithubClientTest TranslationReviewsTest UpdatesReviewsTest PublicGithubTest; do
  echo "-- $t"
  java -cp "$OUT:$JSON_JAR" "app.kivo.store.$t"
done
echo "JVM SUITES: ALL GREEN"
