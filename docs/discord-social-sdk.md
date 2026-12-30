# Discord Rich Presence on Android

Natune's Nightly, stable and IzzyOnDroid APKs use Metrolist's browser OAuth
flow with PKCE. The app exchanges the authorization code for OAuth tokens and
uses them for Rich Presence. If you linked Discord in a previous Nightly that
bundled the native SDK, sign out in Natune's Discord settings and link your
account again. The two flows use different OAuth clients.

## Optional Discord Social SDK

The official Discord Social SDK 1.10.19337 handles its own OAuth and presence
connection. A build includes it only when both conditions hold:

- Gradle is invoked with `-Pnatune.discordSdk=true`;
- the licensed AAR exists at
  `third_party/discord-social-sdk/android/discord_partner_sdk.aar`.

Otherwise, including when only one condition holds, `androidApp` adds no AAR or
AndroidX Browser dependency, prefab package, CMake external native build, or
`natune_discord_social` library. The shared API reports the SDK as unavailable,
and desktop/iOS implementations reject unsupported operations cleanly. The
existing `metrolist-auth` browser callback is unchanged.

## Local SDK-enabled builds

Place the Android AAR at the path above, then run:

```bash
./gradlew :androidApp:assembleDebug -Pnatune.discordSdk=true
```

Enabled builds add the local AAR and the version-catalog AndroidX Browser
dependency, use prefab and `c++_shared`, and define only
`NATUNE_DISCORD_SOCIAL_SDK` for the minimal CMake project. CMake links the
`natune_discord_social` JNI target against
`discord_partner_sdk::discord_partner_sdk` with 16 KB maximum page alignment.

A generated manifest overlay declares
`com.discord.socialsdk.AuthenticationActivity` with the scheme-only
`discord-<application id>` redirect filter. It removes only
`com.discord.socialsdk.ForegroundService`; permissions and components used by
other app features are not removed.

## Application ID and redirects

The default application ID is Natune's public client ID,
`1569030685010821170`. Set `DISCORD_APPLICATION_ID` in `local.properties`
or the environment to override it; local properties take precedence. Invalid or
non-positive values use the default. The SDK uses this same ID for authorization and presence. SDK-free builds retain the browser client's `1447278780795064401` ID and `metrolist-auth://discord/callback` redirect. No OAuth client secret or access token is stored in source or BuildConfig.

For the default ID, the SDK redirect is:

```text
discord-1569030685010821170:/authorize/callback
```

The shared Android bridge uses `CreateAuthorizationCodeVerifier`,
`AuthorizationArgs` with default presence scopes plus `identify`,
`Authorize`, `GetToken`, `RefreshToken`, `UpdateToken(Bearer, ...)` and
`Connect`. Presence updates carry details, state, assets, millisecond
timestamps and up to two buttons; passing no activity clears presence. Native
operations and the 200 ms callback pump run serially on the main thread, with
20-second transport/refresh timeouts and a five-minute interactive authorization
timeout. Closing disconnects the client, stops the pump and settles outstanding
operations.

At application startup, the main process supplies the BuildConfig application ID
and enabled flag before Discord RPC initialization. An activity lifecycle
callback reflectively invokes `DiscordSocialSdkInit.setEngineActivity` for
`MainActivity`, so SDK-free builds do not require AAR classes at compile time.

## CI and verification

When a caller opts in, the fetch action downloads the pinned AAR from the private
`NatuneGroup/discord-social-sdk` mirror and verifies its SHA-256. Pull-request
and debug jobs do not fetch the private SDK or receive its token. For
SDK-enabled builds, APK verification runs `scripts/check_discord_sdk_apk.py`,
which requires both
`libdiscord_partner_sdk.so` and `libnatune_discord_social.so` for every
packaged ABI.

These commands document CI configuration; they are not a claim that a local
Gradle build, device test, or SDK-enabled native compilation has been run.

References: [mobile account linking](https://docs.discord.com/developers/discord-social-sdk/development-guides/account-linking-on-mobile),
[mobile SDK guide](https://discord.com/developers/docs/social-sdk/md_pages_2mobile.html),
[C++ getting started](https://discord.com/developers/docs/social-sdk/getting_started.html).
