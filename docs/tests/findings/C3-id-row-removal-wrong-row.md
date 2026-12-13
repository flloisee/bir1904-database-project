# C3: Removing an ID row removes the wrong row, leaving an invisible field that blocks submit

[Back to index](README.md)

**Severity:** Critical
**Area:** UI (`NewFormPanel.removeIdRow`, `ui/src/NewFormPanel.java:389`)

Each ID row adds two components: the card and a spacer. `removeIdRow` deletes the card and then deletes the component at `idx`. After the card is removed, index `idx` is the next card, not the spacer. Removing the last of three rows deletes the second row's card:

```
before: rows=3 cardsInContainer=3
after removing LAST of 3:
  rows list size=2
  cards actually in container=1
  row0 card attached=true
  row1 card attached=false   <-- should be true (row1 remains)
```

The second row still exists in `idRows`, so validation still checks it:

```
validation result: ID Number is required (ID #2).
```

The user sees one visible row, fills it, and is told to fill "ID #2", which has no visible input. Adding more rows does not bring the hidden row back.

**Reproduce:**
1. Start the app and open New Form.
2. Click "+ Add another ID" twice. Three rows are visible.
3. Click Remove on the third (last) row. Only one row remains visible.
4. Fill every required field and the one visible ID row.
5. Submit. The form reports "ID Number is required (ID #2)."
6. Search the visible form for the second row. It is not there.

**Fix:** Remove by the actual component index:

```java
int cardIndex = idRowsContainer.getComponentZOrder(row.card);
idRowsContainer.remove(cardIndex);            // card
if (cardIndex < idRowsContainer.getComponentCount()) idRowsContainer.remove(cardIndex); // its spacer
```
