package com.stata.sfi;
import java.util.*;
/** Stand-in for Stata's class of the same name, used only by the self-test (never shipped). */
public final class Macro { public static final Map<String,String> locals = new HashMap<>();
  public static int setLocal(String n, String v) { locals.put(n, v); return 0; }
  public static String getLocal(String n) { return locals.get(n); } }
