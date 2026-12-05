// SPDX-License-Identifier: GPL-3.0-only
// Reads the persisted preference registry from the COMPILED Kotlin oracle and
// emits it as JSON. No Kotlin source is authored or modified here: this script
// only calls the public static getter that the existing registry already
// exposes, so the oracle stays the single source of truth.
//
// Run through scripts/dump-settings-registry.sh, which builds the classpath.

import java.util.List;
import moe.rukamori.archivetune.shared.domain.settings.PreferenceKey;
import moe.rukamori.archivetune.shared.domain.settings.PersistedPreferenceRegistryKt;

List<?> keys = PersistedPreferenceRegistryKt.getPersistedPreferenceKeys();

StringBuilder out = new StringBuilder();
out.append("[\n");
for (int i = 0; i < keys.size(); i++) {
    PreferenceKey<?> key = (PreferenceKey<?>) keys.get(i);
    // name and kind are the whole persisted identity: DataStore keys on both.
    out.append("  {\"name\":\"").append(key.getName())
       .append("\",\"kind\":\"").append(key.getKind().name()).append("\"}");
    if (i < keys.size() - 1) out.append(",");
    out.append("\n");
}
out.append("]\n");
System.out.print(out);
/exit