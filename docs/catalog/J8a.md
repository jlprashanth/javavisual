# Test catalog: J8a: classes and objects

Generated from programs that were compiled and run with JDK 21. Format: `docs/INTERPRETER_SPEC.md` section 9.

### TC-O01 · An object lives on the heap; fields start at default values; this points at the current object

Creating an object: New step (fields at defaults), Call into the constructor, its body, Return, then the statement's own step.

```case
id: TC-O01
level: J8a
kind: run
differential: yes
stdout: "0 clicks\n2\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Counter c = new Counter("clicks");
        System.out.println(c.count + " " + c.label);
        c.increment();
        c.increment();
        System.out.println(c.getCount());
    }
}

class Counter {
    int count;
    String label;

    Counter(String label) {
        this.label = label;
    }

    void increment() {
        count++;
    }

    int getCount() {
        return count;
    }
}
```

```checks
count line=3 event=New : 1
count line=3 event=Declare : 1
events line=15 : Call(new Counter)
events line=16 : Assign(.label null->"clicks" =)
events line=20 : Assign(.count 0->1 ++) | Assign(.count 1->2 ++)
depth line=20 hit=1 : 2
outcome : Normal
```

### TC-O02 · Pass-by-value with an object reference: the callee can change the object, but cannot change which object the caller holds

```case
id: TC-O02
level: J8a
kind: run
differential: yes
stdout: "99 99\n99\ntrue\n"
```

```java
public class Main {
    static void change(Box b) {
        b.value = 99;
    }

    static void replace(Box b) {
        b = new Box(-1);
        b.value = -2;
    }

    public static void main(String[] args) {
        Box box = new Box(1);
        Box same = box;
        change(box);
        System.out.println(box.value + " " + same.value);
        replace(box);
        System.out.println(box.value);
        System.out.println(box == same);
    }
}

class Box {
    int value;

    Box(int v) {
        value = v;
    }
}
```

```checks
alias line=3 hit=1 : b==main.box
alias line=7 event=Assign hit=1 : b!=main.box
alias line=17 hit=1 : box==same
outcome : Normal
```

### TC-O03 · A static field belongs to the class; an instance field belongs to each object

```case
id: TC-O03
level: J8a
kind: run
differential: yes
stdout: "1 2 2\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Ticket a = new Ticket();
        Ticket b = new Ticket();
        System.out.println(a.number + " " + b.number + " " + Ticket.issued);
    }
}

class Ticket {
    static int issued = 0;
    int number;

    Ticket() {
        issued++;
        number = issued;
    }
}
```

```checks
outcome : Normal
```

### TC-O09 · equals, hashCode and toString written by hand

```case
id: TC-O09
level: J8a
kind: run
differential: yes
stdout: "false\ntrue\n(1, 2)\np=(1, 2)\ntrue\nfalse\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Point a = new Point(1, 2);
        Point b = new Point(1, 2);
        System.out.println(a == b);
        System.out.println(a.equals(b));
        System.out.println(a);
        System.out.println("p=" + a);
        System.out.println(a.hashCode() == b.hashCode());
        System.out.println(a.equals("(1, 2)"));
    }
}

class Point {
    int x;
    int y;

    Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Point)) return false;
        Point p = (Point) o;
        return x == p.x && y == p.y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
```

```checks
outcome : Normal
```

### TC-O10 · Calling a method on null throws NullPointerException

```case
id: TC-O10
level: J8a
kind: run
differential: yes
stdout: "before\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Dog d = null;
        System.out.println("before");
        d.speak();
        System.out.println("after");
    }
}

class Dog {
    void speak() {
        System.out.println("Woof");
    }
}
```

```checks
events line=5 : Throw(NullPointerException) | Unwind(main)
outcome : Uncaught NullPointerException
```

### TC-O11 · The overload is chosen from the declared type of the argument, not the object inside it

```case
id: TC-O11
level: J8a
kind: run
differential: yes
stdout: "Object\nString\n"
```

```java
public class Main {
    static void f(Object o) {
        System.out.println("Object");
    }

    static void f(String s) {
        System.out.println("String");
    }

    public static void main(String[] args) {
        Object o = "text";
        f(o);
        f("text");
    }
}
```

```checks
outcome : Normal
```

### TC-E26 · private members are visible only inside their own class; a missing constructor

```case
id: TC-E26
level: J8a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        Account a = new Account(100);
        System.out.println(a.balance);
        Account b = new Account();
    }
}

class Account {
    private int balance;

    Account(int balance) {
        this.balance = balance;
    }
}
```

```checks
diag : COMPILE E019 line=4
diag : COMPILE E009 line=5
```

javac reports (for reference only; the app shows its own plain-English message):

- line 4: balance has private access in Account
- line 5: constructor Account in class Account cannot be applied to given types;
