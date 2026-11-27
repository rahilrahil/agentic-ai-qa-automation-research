# AI API-use and deadline tracking

The local AI configuration records the current development funding limit (`10.00` USD), request timeout, diagnosis deadline, technical retry count, response-size limit and usage-log path. The configuration is ignored because it contains the API key; only the example template is committed.

The diagnosis client records one redacted JSONL record for every attempted call or explicit abstention. A record includes start/end time, latency, attempt count, deadline outcome, input/output/reasoning token counts when the provider returns them, an optional cost field and an outcome label. It never stores the API key, prompt, model response or fault metadata.

The approved internal execution settings are `ai.diagnosisDeadlineSeconds=20` and `ai.maxTechnicalRetries=1`. A technical retry counts as another API attempt and is included in the usage record. The proposal's separate 10-second readiness wait remains unchanged.
