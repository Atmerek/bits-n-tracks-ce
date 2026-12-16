#!/usr/bin/env bash
set -euo pipefail

MODRINTH_API="https://api.modrinth.com/v2"
MODRINTH_PROJECT="bits-n-tracks-ce"
CURSEFORGE_API="https://minecraft.curseforge.com/api"
AGENT="${GITHUB_REPOSITORY:-local}-ci"

list_modrinth() {
  curl -fsS --retry 3 -A "$AGENT" "$MODRINTH_API/project/$MODRINTH_PROJECT/version" \
    | jq -r '.[] | select(.version_type == "alpha" and (.version_number | contains("-alpha."))) | .id'
}

delete_modrinth() {
  local id status failed=0
  for id in "$@"; do
    status="$(curl -sS -o /dev/null -w '%{http_code}' -X DELETE -A "$AGENT" -H "Authorization: $MODRINTH_TOKEN" "$MODRINTH_API/version/$id")"
    if [ "$status" = "204" ]; then
      echo "Deleted the old alpha $id from Modrinth"
    else
      echo "::error::Modrinth answered $status when deleting the old alpha $id. The MODRINTH_TOKEN secret needs the 'Delete versions' scope."
      failed=1
    fi
  done
  return "$failed"
}

last_curseforge() {
  { gh release view dev --json body --jq .body 2>/dev/null || true; } \
    | sed -n 's/^<!-- curseforge \([0-9][0-9]*\) \([0-9A-Za-z.-]*\) -->.*$/\1 \2/p' | head -n 1
}

outdate_curseforge() {
  local id="${1:-}" version="${2:-}" project metadata
  if [ -z "$id" ] || [ -z "$version" ]; then
    return 0
  fi
  project="$(sed -n 's/^curseforge_project_id=//p' gradle.properties | tr -d '[:space:]')"
  metadata="$(jq -cn --argjson id "$id" --arg name "$version (outdated dev build)" '{fileID: $id, displayName: $name}')"
  if curl -fsS -o /dev/null -A "$AGENT" -H "X-Api-Token: $CURSEFORGE_TOKEN" --form-string "metadata=$metadata" \
    "$CURSEFORGE_API/projects/$project/update-file"; then
    echo "Marked $version as outdated on CurseForge"
  else
    echo "::warning::Could not mark $version as outdated on CurseForge."
  fi
  echo "::notice title=Archive the old CurseForge alpha::Archive $version (file $id) on the CurseForge author dashboard, the API cannot do it."
}

command="$1"
shift
"$command" "$@"
