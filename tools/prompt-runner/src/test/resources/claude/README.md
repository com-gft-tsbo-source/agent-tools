Recorded output of `claude -p --output-format json` for the tests of the `claude` adapter. A human records
it, never an Agent; `session_id`, `uuid` and `credential_expires_at` are then set to the neutral values here.

    echo "Say ok" | claude -p --output-format json --model haiku > success.json
    echo "Say ok" | claude -p --output-format json --model no-such-model > invalid-model.json 2> invalid-model.stderr.txt
