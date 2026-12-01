-- The palette now keeps more of each artwork's colours (palette.ts: DISTINCT,
-- MIN_SHARE). Clear the lists worked out the old way; each artwork's colours
-- are worked out again, lazily, the next time it is served. No data is lost:
-- they are derived from the image.
UPDATE "artworks" SET "main_colours" = NULL WHERE "main_colours" IS NOT NULL;
