# Weblate API notes

This file records how the hosted Weblate API behaves for this project, especially the
parts that are easy to confuse with a conventional "lint" API.

As of 2026-12-08 the project/component slugs are:

```text
project:   persian-calendar
component: persian-calendar
base URL:  https://hosted.weblate.org/api
```

## Authentication

Use a personal API token. Do not put the token in this repository or in a committed
script:

```bash
curl -H "Authorization: Token $WEBLATE_TOKEN" \
  https://hosted.weblate.org/api/components/persian-calendar/persian-calendar/
```

## Checks are not a standalone API resource

Weblate calls these "checks"; older documentation and discussion sometimes call them
"lint". There is no `/checks/` endpoint that lists check definitions or check results.

Check results are exposed through **translation units**:

```text
GET /translations/{project}/{component}/{language}/units/
```

Useful filters:

```text
?q=has:check          # units with at least one failing check
?q=check:end_stop     # units failing a specific check
```

The unit detail object has:

```json
{
  "id": 229969564,
  "context": "year_version",
  "source": ["Year version %1$s-%2$s"],
  "target": ["Year version %1$s-%2$s"],
  "extra_flags": "",
  "has_failing_check": true
}
```

`has_failing_check` only says that something failed. It does **not** contain the check
name or check ID. To identify the check, query the known check IDs one at a time and
look at the result count.

`source` and `target` are arrays because a translation can contain plural forms. For
singular strings, index `[0]`.

## Check IDs used here

These are strings such as:

```text
end_stop
punctuation_spacing
same
multiple_failures
```

They are Weblate check IDs, not Android Lint IDs. There is no API call that returns the
complete catalog of check IDs; use the Weblate UI as the reference and confirm with:

```bash
curl --get \
  -H "Authorization: Token $WEBLATE_TOKEN" \
  --data-urlencode 'q=check:end_stop' \
  'https://hosted.weblate.org/api/translations/persian-calendar/persian-calendar/fa/units/'
```

`q=has:check` is the quick way to find all currently failing units for one language.

## Statistics

Use the component statistics endpoint for an overview:

```text
GET /components/persian-calendar/persian-calendar/statistics/
```

Each result contains `translated`, `total`, and `failing`. `failing` is an aggregate
count; it does not identify the check or the specific unit.

Example:

```bash
curl -H "Authorization: Token $WEBLATE_TOKEN" \
  'https://hosted.weblate.org/api/components/persian-calendar/persian-calendar/statistics/'
```

## Suppressing an abbreviation or other check for one unit

`extra_flags` is writable with `PATCH`:

```bash
curl -X PATCH \
  -H "Authorization: Token $WEBLATE_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"extra_flags":"ignore-end-stop"}' \
  'https://hosted.weblate.org/api/units/229969564/'
```

This was used for the `march_equinox_in_city` translations where the final dot is
part of an abbreviation such as `d.C.`, `n. Chr.`, or `н. э.`, not sentence punctuation.

Prefer a per-unit flag over a component-wide `ignore-end-stop`: a component-wide flag
would hide real sentence-punctuation mistakes in every string.

Component-level flags are visible and editable on the component API, for example:

```text
check_flags
```

## Read-only source languages

The English source and Persian translation are restricted in this project:

- the English source is read-only because the component has `edit_template=false`;
- Persian has suggestions disabled and direct editing restricted.

The language workflow is available at:

```text
GET/PATCH /projects/{project}/languages/{language}/workflow/
```

For example:

```bash
curl -X PATCH \
  -H "Authorization: Token $WEBLATE_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"enable_suggestions":false,"restrict_direct_editing":true}' \
  'https://hosted.weblate.org/api/projects/persian-calendar/languages/fa/workflow/'
```

This is separate from the check API: the workflow controls who may edit, while `units`
and `statistics` describe check failures.

## Practical lookup flow

```bash
# 1. Find failing units in one language
curl --get \
  -H "Authorization: Token $WEBLATE_TOKEN" \
  --data-urlencode 'q=has:check' \
  'https://hosted.weblate.org/api/translations/persian-calendar/persian-calendar/fa/units/'

# 2. Identify the check by testing candidate IDs
curl --get \
  -H "Authorization: Token $WEBLATE_TOKEN" \
  --data-urlencode 'q=check:end_stop' \
  'https://hosted.weblate.org/api/translations/persian-calendar/persian-calendar/fa/units/'

# 3. Optionally suppress only that unit
curl -X PATCH \
  -H "Authorization: Token $WEBLATE_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"extra_flags":"ignore-end-stop"}' \
  'https://hosted.weblate.org/api/units/{unit-id}/'
```

## Forcing a re-scan after a source-only change

A repository pull can update `remote_commit` while leaving the unit data stale. After
changing a source string, re-scan the files before trusting statistics:

```bash
# Fetch the repository
curl -X POST \
  -H "Authorization: Token $WEBLATE_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operation":"pull"}' \
  'https://hosted.weblate.org/api/components/persian-calendar/persian-calendar/repository/'

# Reparse the translation files and refresh the units
curl -X POST \
  -H "Authorization: Token $WEBLATE_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operation":"file-scan"}' \
  'https://hosted.weblate.org/api/components/persian-calendar/persian-calendar/repository/'
```

Without the `file-scan`, a changed source string can still appear in the API with its
old value, and the check counts can be misleading.

## Gotchas

- `q` must be URL-encoded; use `curl --get --data-urlencode` rather than putting a raw
  query string in the URL.
- Unit IDs are global numeric IDs, not translation-local indices.
- `has:check` and `check:<id>` are filters on the units endpoint; neither is a separate
  lint endpoint.
- The unit payload does not name the failed check; use `has_failing_check` plus
  `check:<id>` queries.
- Statistics can lag behind a repository push while Weblate updates and recalculates
  checks.
- Do not commit the API token. Use an environment variable or a local, untracked shell
  setup.
