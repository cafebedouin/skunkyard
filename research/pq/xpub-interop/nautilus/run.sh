#!/usr/bin/env bash
# Run Nautilus's own HdKey (src/chains/ergo/hdKey.ts at nautls/nautilus-wallet 8c65c2e, unchanged but for its NETWORK
# import) with its pinned @fleet-sdk packages on the old and new tachys exports. Needs node >= 22 (type stripping), npm, curl.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd); w=$(mktemp -d); trap 'rm -rf "$w"' EXIT
cp "$here/probe.ts" "$here/ergo-const.ts" "$w/"; cd "$w"
curl -fsSL https://raw.githubusercontent.com/nautls/nautilus-wallet/8c65c2ed7a/src/chains/ergo/hdKey.ts \
  | sed 's#"@/constants/ergo"#"./ergo-const.ts"#' > hdKey.ts
npm init -y >/dev/null; npm pkg set type=module >/dev/null
npm i --ignore-scripts --silent @fleet-sdk/wallet@0.12.0 @fleet-sdk/crypto@0.11.0 @fleet-sdk/core@0.12.0
node probe.ts
