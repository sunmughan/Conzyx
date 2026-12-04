# Mobile Harness Extended FCM Remote Events

Mobile Harness Extended uses Firebase Cloud Messaging only as a remote transport. Local Android/Linux runtime notifications remain on the Android notification path and do not depend on FCM.

## Online flavor

Both flavors include Firebase Messaging and register `MheMessagingService`.

The service accepts data-oriented events with this contract:

- `title` — notification title.
- `body` — notification body.
- `route` — optional in-app route/context string carried into the launch intent.
- `type` — optional event type for future routing/analytics.
- `messageId` — supplied by FCM when available; it is used to derive a stable notification id.

For events that require Mobile Harness Extended to own presentation, send a data message rather than depending on an FCM notification payload. Background notification payloads can be rendered directly by the FCM SDK.

Example data payload:

```json
{
  "data": {
    "title": "Agent session completed",
    "body": "The background coding task finished in mobile-harness.",
    "route": "project/mobile-harness/session/current",
    "type": "agent_task_completed"
  }
}
```

The app presents the resulting notification itself (`MheMessagingService` builds its own local notification), so tap behavior and notification permissions remain with the app.

## Token lifecycle

No FCM registration token is persisted or transmitted anywhere. There is no `getToken` call in the app and no server ever received a token; the earlier `PushTokenStore` was deleted. The token can be fetched on demand via FirebaseMessaging if a backend ever needs it.

## Offline flavor

Firebase Messaging is shared across both flavors (`app/build.gradle.kts`), so the offline flavor also includes the messaging service. Its local runtime remains fully independent of FCM.

## Credential boundary

Do not place Firebase service-account private keys, FCM server credentials, or Antigravity OAuth/session credentials in the Android application. Server-side FCM HTTP v1 authentication belongs on a trusted backend.
