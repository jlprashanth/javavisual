# Test catalog: Unsupported features (every level)

Generated from programs that were compiled and run with JDK 21. Format: `docs/INTERPRETER_SPEC.md` section 9.

### TC-U01 · Keyboard input is not supported; inputs arrive as variables

```case
id: TC-U01
level: ALL
kind: unsupported
```

```java
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        System.out.println(n);
    }
}
```

```checks
diag : UNSUPPORTED "Scanner (keyboard input)"
```

### TC-U02 · var

```case
id: TC-U02
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        var x = 5;
        System.out.println(x);
    }
}
```

```checks
diag : UNSUPPORTED "var (type inference for locals)"
```

### TC-U03 · Arrow-form switch

```case
id: TC-U03
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        int d = 1;
        switch (d) {
            case 1 -> System.out.println("one");
            default -> System.out.println("other");
        }
    }
}
```

```checks
diag : UNSUPPORTED "switch with arrows (->)"
```

### TC-U04 · Text block

```case
id: TC-U04
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        String s = """
            hello
            """;
        System.out.println(s);
    }
}
```

```checks
diag : UNSUPPORTED "text blocks (triple quotes)"
```

### TC-U05 · Record

```case
id: TC-U05
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        Point p = new Point(1, 2);
        System.out.println(p.x());
    }
}

record Point(int x, int y) {
}
```

```checks
diag : UNSUPPORTED "records"
```

### TC-U06 · Class declared inside another class

```case
id: TC-U06
level: ALL
kind: unsupported
```

```java
public class Main {
    static class Inner {
        int v = 1;
    }

    public static void main(String[] args) {
        System.out.println(new Inner().v);
    }
}
```

```checks
diag : UNSUPPORTED "classes declared inside another class"
```

### TC-U07 · Declaring your own generic class

```case
id: TC-U07
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        Box<String> b = new Box<>();
        b.value = "x";
        System.out.println(b.value);
    }
}

class Box<T> {
    T value;
}
```

```checks
diag : UNSUPPORTED "declaring your own generic class or method (<T>)"
```

### TC-U08 · Threads

```case
id: TC-U08
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        Thread t = new Thread(() -> System.out.println("x"));
        t.start();
    }
}
```

```checks
diag : UNSUPPORTED "threads"
```

### TC-U09 · Enum

```case
id: TC-U09
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        Color c = Color.RED;
        System.out.println(c);
    }
}

enum Color {
    RED, GREEN
}
```

```checks
diag : UNSUPPORTED "enum types"
```

### TC-U10 · Varargs

```case
id: TC-U10
level: ALL
kind: unsupported
```

```java
public class Main {
    static int sum(int... nums) {
        int total = 0;
        for (int n : nums) {
            total += n;
        }
        return total;
    }

    public static void main(String[] args) {
        System.out.println(sum(1, 2, 3));
    }
}
```

```checks
diag : UNSUPPORTED "varargs (...)"
```

### TC-U11 · instanceof with a pattern variable

```case
id: TC-U11
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        Object o = "text";
        if (o instanceof String s) {
            System.out.println(s.length());
        }
    }
}
```

```checks
diag : UNSUPPORTED "instanceof with a pattern variable"
```

### TC-U12 · A JDK class the interpreter does not model

```case
id: TC-U12
level: ALL
kind: unsupported
```

```java
import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        LocalDate d = LocalDate.of(2026, 1, 1);
        System.out.println(d);
    }
}
```

```checks
diag : UNSUPPORTED "class LocalDate"
```

### TC-U13 · A real JDK method the interpreter does not model

```case
id: TC-U13
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        String s = "abc";
        System.out.println(s.codePointAt(0));
    }
}
```

```checks
diag : UNSUPPORTED "String.codePointAt()"
```

### TC-U14 · Random numbers would make every run different

```case
id: TC-U14
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        double r = Math.random();
        System.out.println(r);
    }
}
```

```checks
diag : UNSUPPORTED "random numbers (Math.random, Random)"
```

### TC-U15 · try-with-resources

```case
id: TC-U15
level: ALL
kind: unsupported
```

```java
public class Main {
    public static void main(String[] args) {
        try (java.io.StringReader r = new java.io.StringReader("x")) {
            System.out.println("open");
        }
    }
}
```

```checks
diag : UNSUPPORTED "try-with-resources"
```
