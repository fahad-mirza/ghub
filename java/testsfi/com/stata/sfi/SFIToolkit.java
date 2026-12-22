package com.stata.sfi;
/** Stand-in for Stata's class of the same name, used only by the self-test (never shipped). */
public final class SFIToolkit {
  public static final StringBuilder log = new StringBuilder();
  public static boolean echo = false;
  public static void displayln(String s) { log.append(s).append('\n'); if (echo) System.out.println(s); }
  public static void errorln(String s) { log.append(s).append('\n'); if (echo) System.out.println("ERR " + s); }
  public static boolean breakDown = false;
  public static int pollnow() { return breakDown ? 1 : 0; }
  public static void loadStataProxySettings() { } }
