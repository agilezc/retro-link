package org.retrolink.legacy;

/** Theme-owned sound palette. New themes register their own cue resources here. */
final class ThemeSounds {
 static final int CURSOR=0, CONFIRM=1, CATEGORY=2, CANCEL=3, OPTION=4, ERROR=5, SUCCESS=6;
 static final int[] NOTHING={R.raw.retro_key_click,R.raw.retro_key_click,R.raw.retro_key_click,
  R.raw.retro_key_click,R.raw.retro_key_click,R.raw.retro_key_click,R.raw.retro_key_click};
 static final int[] PLAY={R.raw.psp_cursor,R.raw.psp_decide,R.raw.psp_category_decide,
  R.raw.psp_cancel,R.raw.psp_option,R.raw.psp_error,R.raw.psp_system_ok};
 static int resource(String theme,int cue){return ("Play Station".equals(theme)?PLAY:NOTHING)[cue];}
 static float gain(String theme){return "Play Station".equals(theme)?.08f:.0225f;}
 private ThemeSounds(){}
}
