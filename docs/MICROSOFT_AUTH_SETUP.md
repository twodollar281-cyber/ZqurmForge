# Microsoft account sign-in setup

ZqurmForge uses the native-app OAuth authorization-code flow with PKCE. No client secret is used or required in the Android app.

## Register the application

1. Open Microsoft Entra admin center and create an App registration.
2. Choose **Personal Microsoft accounts only** (or the account type that includes personal Microsoft accounts).
3. Add a **Mobile and desktop applications** platform redirect URI:
   `com.zqurmforge.launcher://oauth2redirect`
4. Enable public-client flows if the registration page exposes that setting.
5. Copy the **Application (client) ID**. This ID is public; do not create or embed a client secret.

## Configure a local build

Add the public client ID as a Gradle project property:

```properties
MICROSOFT_CLIENT_ID=your-application-client-id
```

Then build normally:

```bash
./gradlew :app:assembleDebug
```

Alternatively, pass it directly:

```bash
./gradlew :app:assembleDebug -PMICROSOFT_CLIENT_ID=your-application-client-id
```

## Configure GitHub Actions

In the repository settings, add a repository **Actions variable** named `MICROSOFT_CLIENT_ID` containing the Application (client) ID. It is a public identifier, so it belongs in Variables, not Secrets.

The sign-in flow verifies the Xbox Live and XSTS responses, exchanges them for a Minecraft Services token, checks the Minecraft Store entitlement, and retrieves the Java profile. Accounts without Java Edition entitlement are rejected.

The current app keeps the Minecraft access token in memory only. Persistent encrypted refresh-token storage and token renewal are still future work.
