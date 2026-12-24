Unicode's bidi conformance data (Unicode 17.0.0), for tests: a sample of
each of its two test files (https://www.unicode.org/Public/17.0.0/ucd/),
every 50th case with the file's own header, written by `rain -run
tools/ucd/ucd.rain sample` from the files in rain's cache.

- `BidiTest.sample.txt`: cases of bidi classes (with each @Levels and
  @Reorder line), a fiftieth of BidiTest.txt's 770,241 (each paragraph
  direction counted).
- `BidiCharacterTest.sample.txt`: cases of code points, 1,835 of
  BidiCharacterTest.txt's 91,707.

tools/ucd's #test runs both through the Unicode module's UAX #9
(`rain -run tools/ucd/ucd.rain check` runs every case of the whole files:
all of them pass), and Typefaces' `bidi_orders_as_unicodes_test_does` draws
each character test with a font and checks the glyphs' order (all 1,835).

© Unicode, Inc., under the Unicode License V3 (the terms of use the header
names): https://www.unicode.org/license.txt
