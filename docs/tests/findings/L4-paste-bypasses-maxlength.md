# L4: Text-field max length is bypassed by paste

[Back to index](README.md)

**Severity:** Low
**Area:** input (`ui/src/UITheme.java:99`)

The length limit is enforced in `processKeyEvent`, which does not run for paste.

**Reproduce:**
1. Start the app and open New Form.
2. Copy a 20-character string to the clipboard.
3. Paste it into the Agent RDO field, which is created with `UITheme.field(3)`.
4. The field accepts all 20 characters.
5. Submit. The database rejects or truncates the value instead of the field stopping it at entry.

The probe output from the suite was `field maxLen=5, after simulated paste length=10 text=1234567890`.

**Fix:** Use a `DocumentFilter` on the document instead of the key listener.
