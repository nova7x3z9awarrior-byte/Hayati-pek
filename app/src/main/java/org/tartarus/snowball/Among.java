package org.tartarus.snowball;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Internal class used by Snowball stemmers
 */
public class Among {
    public Among (String s, int substring_i, int result) {
        this.s = s.toCharArray();
        this.substring_i = substring_i;
        this.result = result;
        this.method = null;
    }

    public Among (String s, int substring_i, int result, String methodname,
                  Object methodobject) {
        this.s = s.toCharArray();
        this.substring_i = substring_i;
        this.result = result;
        final Class<? extends SnowballProgram> clazz = methodobject.getClass().asSubclass(SnowballProgram.class);
        if (methodname.length() > 0) {
            try {
                Method m = clazz.getDeclaredMethod(methodname);
                m.setAccessible(true);
                this.method = m;
            } catch (NoSuchMethodException e) {
                throw new RuntimeException(String.format(Locale.ENGLISH,
                    "Snowball program '%s' is broken, cannot access method: boolean %s()",
                    clazz.getSimpleName(), methodname
                ), e);
            }
        } else {
            this.method = null;
        }
    }

    final char[] s; /* search string */
    final int substring_i; /* index to longest matching substring */
    final int result; /* result of the lookup */

    // Make sure this is not accessible outside package for Java security reasons!
    final Method method; /* method to use if substring matches */
}
