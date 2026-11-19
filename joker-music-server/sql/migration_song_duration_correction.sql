-- Durations measured from the corresponding MP3/FLAC audio streams.
UPDATE `tb_song`
SET `duration` = CASE `id`
  WHEN 68 THEN '289.33'
  WHEN 410 THEN '261.62'
  WHEN 454 THEN '267.95'
  WHEN 462 THEN '260.67'
  WHEN 475 THEN '257.21'
  WHEN 483 THEN '316.21'
  WHEN 529 THEN '225.25'
  ELSE `duration`
END
WHERE `id` IN (68, 410, 454, 462, 475, 483, 529);
