#!/usr/bin/env bash
# Copyright (C) 2026 FairPhone B.V.
#
# SPDX-FileCopyrightText: 2026. FairPhone B.V.
#
# SPDX-License-Identifier: EUPL-1.2
#
# Prepares the files the Gradle build needs and git ignores:
#   libs/platform-api/*.jar     framework API jars from the system image build
#   keystore/testkey.keystore   the public AOSP test key, used to sign Gradle builds
# Only the AOSP test key is accepted. Any other key (such as Fairphone release keys) is rejected.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
AOSP_TREE=""
ARTIFACTS_DIR=""
# SHA-256 of the AOSP test key certificate (build/make/target/product/security/platform.x509.pem).
AOSP_TEST_KEY_SHA256="C8:A2:E9:BC:CF:59:7C:2F:B6:DC:66:BE:E2:93:FC:13:F2:FC:47:EC:77:BC:6B:2B:0D:52:C1:1F:51:19:2A:B8"

usage() {
    printf 'Usage: %s --artifacts-dir DIR | --tree AOSP_ROOT\n' "$0"
    printf '  --artifacts-dir DIR  directory with framework-minus-apex.jar, framework-connectivity.jar,\n'
    printf '                       framework-permission-s.jar, aosp-test-key.pk8 and aosp-test-key.x509.pem\n'
    printf '  --tree AOSP_ROOT     built AOSP tree; takes the jars from out/ and the AOSP test key\n'
}

while (($#)); do
    case "$1" in
        --tree)
            [[ $# -ge 2 ]] || { usage >&2; exit 2; }
            AOSP_TREE="$2"
            shift 2
            ;;
        --artifacts-dir)
            [[ $# -ge 2 ]] || { usage >&2; exit 2; }
            ARTIFACTS_DIR="$2"
            shift 2
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            usage >&2
            exit 2
            ;;
    esac
done

if [[ -n "$ARTIFACTS_DIR" ]]; then
    FRAMEWORK_JAR="$ARTIFACTS_DIR/framework-minus-apex.jar"
    CONNECTIVITY_JAR="$ARTIFACTS_DIR/framework-connectivity.jar"
    PERMISSION_JAR="$ARTIFACTS_DIR/framework-permission-s.jar"
    TEST_KEY="$ARTIFACTS_DIR/aosp-test-key.pk8"
    TEST_CERT="$ARTIFACTS_DIR/aosp-test-key.x509.pem"
elif [[ -n "$AOSP_TREE" ]]; then
    FRAMEWORK_JAR="$AOSP_TREE/out/target/common/obj/JAVA_LIBRARIES/framework-minus-apex_intermediates/classes.jar"
    CONNECTIVITY_JAR="$AOSP_TREE/out/target/common/obj/JAVA_LIBRARIES/framework-connectivity.com.android.tethering_intermediates/classes.jar"
    PERMISSION_JAR="$AOSP_TREE/out/target/common/obj/JAVA_LIBRARIES/framework-permission-s.com.android.permission_intermediates/classes.jar"
    # AOSP names its test key for the system UID "platform"; the fingerprint check below makes sure
    # it is the public test key and not a release key.
    TEST_KEY="$AOSP_TREE/build/make/target/product/security/platform.pk8"
    TEST_CERT="$AOSP_TREE/build/make/target/product/security/platform.x509.pem"
else
    usage >&2
    exit 2
fi

for input in "$FRAMEWORK_JAR" "$CONNECTIVITY_JAR" "$PERMISSION_JAR" "$TEST_KEY" "$TEST_CERT"; do
    if [[ ! -f "$input" ]]; then
        printf 'Required file not found: %s\n' "$input" >&2
        exit 1
    fi
done

command -v openssl >/dev/null || { printf 'openssl is required.\n' >&2; exit 1; }
command -v keytool >/dev/null || { printf 'keytool is required (install a JDK).\n' >&2; exit 1; }

CERT_SHA256="$(openssl x509 -in "$TEST_CERT" -noout -fingerprint -sha256 | sed 's/^.*=//' | tr 'a-f' 'A-F')"
if [[ "$CERT_SHA256" != "$AOSP_TEST_KEY_SHA256" ]]; then
    printf 'Refusing %s: it is not the AOSP test key.\n' "$TEST_CERT" >&2
    printf '  expected SHA-256 %s\n  found    SHA-256 %s\n' "$AOSP_TEST_KEY_SHA256" "$CERT_SHA256" >&2
    printf 'Gradle builds must only be signed with the AOSP test key.\n' >&2
    exit 1
fi

KEYSTORE_PASSWORD="${TESTKEY_KEYSTORE_PASSWORD:-android}"
TEMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TEMP_DIR"' EXIT
umask 077

mkdir -p "$PROJECT_ROOT/libs/platform-api" "$PROJECT_ROOT/keystore"
cp "$FRAMEWORK_JAR" "$PROJECT_ROOT/libs/platform-api/framework-minus-apex.jar"
cp "$CONNECTIVITY_JAR" "$PROJECT_ROOT/libs/platform-api/framework-connectivity.jar"
cp "$PERMISSION_JAR" "$PROJECT_ROOT/libs/platform-api/framework-permission-s.jar"

openssl pkcs8 -inform DER -in "$TEST_KEY" -nocrypt -out "$TEMP_DIR/testkey.pem"
openssl pkcs12 -export \
    -in "$TEST_CERT" \
    -inkey "$TEMP_DIR/testkey.pem" \
    -name testkey \
    -out "$TEMP_DIR/testkey.p12" \
    -passout "pass:$KEYSTORE_PASSWORD"
rm -f "$PROJECT_ROOT/keystore/testkey.keystore"
keytool -importkeystore -noprompt \
    -srckeystore "$TEMP_DIR/testkey.p12" \
    -srcstoretype PKCS12 \
    -srcstorepass "$KEYSTORE_PASSWORD" \
    -srcalias testkey \
    -destkeystore "$PROJECT_ROOT/keystore/testkey.keystore" \
    -deststoretype JKS \
    -deststorepass "$KEYSTORE_PASSWORD" \
    -destkeypass "$KEYSTORE_PASSWORD" \
    -destalias testkey 2>/dev/null
chmod 600 "$PROJECT_ROOT/keystore/testkey.keystore"

printf 'Framework API jars: %s/libs/platform-api\n' "$PROJECT_ROOT"
printf 'AOSP test key keystore: %s/keystore/testkey.keystore\n' "$PROJECT_ROOT"
