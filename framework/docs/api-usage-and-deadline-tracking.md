# AI API-use and deadline tracking

The local AI configuration records the current development funding limit (`10.00` USD), request timeout, diagnosis deadline, technical retry count, response-size limit and usage-log path. The configuration is ignored because it contains the API key; only the example template is committed.

The diagnosis client records one redacted JSONL record for every attempted call or explicit abstention. A record includes start/end time, latency, attempt count, deadline outcome, input/output/reasoning token counts when the provider returns them, an optional cost field and an outcome label. It never stores the API key, prompt, model response or fault metadata.

`ai.diagnosisDeadlineSeconds=0` is an intentional unresolved setting: the proposal/supervisor record requires the complete diagnosis deadline to be selected during pilot work. While it is zero, the client records `deadline-not-configured` and abstains before making a network call. No deadline value is invented here.
