# Test catalog: J1b: remaining primitive types, wrappers, Math

Generated from programs that were compiled and run with JDK 21. Format: `docs/INTERPRETER_SPEC.md` section 9.

### TC-A09 · Narrowing casts cut bits off; double to int truncates and clamps

```case
id: TC-A09
level: J1b
kind: run
differential: yes
stdout: "3\n-3\n65\nB\n-56\n4464\n2147483647\n-294967296\n2\n"
```

```java
public class Main {
    public static void main(String[] args) {
        System.out.println((int) 3.99);
        System.out.println((int) -3.99);
        System.out.println((int) 'A');
        System.out.println((char) 66);
        System.out.println((byte) 200);
        System.out.println((short) 70000);
        System.out.println((int) 3e10);
        System.out.println((int) 4000000000L);
        System.out.println((long) 2.9);
    }
}
```

```checks
outcome : Normal
```

### TC-A15 · Wrapper types: == compares references, the small-value cache, parsing

Integer values from -128 to 127 are cached, so a == b is true and c == d is false.

```case
id: TC-A15
level: J1b
kind: run
differential: yes
stdout: "true\nfalse\ntrue\n43 44\n2147483647 -2147483648\n5.0 101 1\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Integer a = 127;
        Integer b = 127;
        Integer c = 128;
        Integer d = 128;
        System.out.println(a == b);
        System.out.println(c == d);
        System.out.println(c.equals(d));
        int n = Integer.parseInt("42") + 1;
        Integer boxed = n;
        int back = boxed + 1;
        System.out.println(n + " " + back);
        System.out.println(Integer.MAX_VALUE + " " + Integer.MIN_VALUE);
        double dd = Double.parseDouble("2.5");
        String s = String.valueOf(10) + 1;
        System.out.println(dd * 2 + " " + s + " " + Integer.toString(7).length());
    }
}
```

```checks
outcome : Normal
```

### TC-A16 · Math methods and their return types

```case
id: TC-A16
level: J1b
kind: run
differential: yes
stdout: "7\n-5\n4\n1024.0\n1024\n7.0\n3\n-2\n-2.0\n2.0\n"
```

```java
public class Main {
    public static void main(String[] args) {
        System.out.println(Math.max(3, 7));
        System.out.println(Math.min(-1, -5));
        System.out.println(Math.abs(-4));
        System.out.println(Math.pow(2, 10));
        System.out.println((int) Math.pow(2, 10));
        System.out.println(Math.sqrt(49.0));
        System.out.println(Math.round(2.5));
        System.out.println(Math.round(-2.5));
        System.out.println(Math.floor(-1.1));
        System.out.println(Math.ceil(1.1));
    }
}
```

```checks
outcome : Normal
```

### TC-A21 · byte, short, float and long limits

```case
id: TC-A21
level: J1b
kind: run
differential: yes
stdout: "-128 -32768\n1.1 1.100000023841858\n0.33333334\n-9223372036854775808\nA\n9223372036854775807 -128\n"
```

```java
public class Main {
    public static void main(String[] args) {
        byte b = 127;
        b++;
        short s = 32767;
        s += 1;
        float f = 1.1f;
        double d = f;
        float third = 1.0f / 3;
        long big = 9223372036854775807L;
        big++;
        char c = 65;
        System.out.println(b + " " + s);
        System.out.println(f + " " + d);
        System.out.println(third);
        System.out.println(big);
        System.out.println(c);
        System.out.println(Long.MAX_VALUE + " " + Byte.MIN_VALUE);
    }
}
```

```checks
outcome : Normal
```
