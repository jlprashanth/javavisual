# Test catalog: J8b: inheritance, abstract classes, interfaces

Generated from programs that were compiled and run with JDK 21. Format: `docs/INTERPRETER_SPEC.md` section 9.

### TC-O04 · Constructor chaining: parent first, field initializers next, then the constructor body

```case
id: TC-O04
level: J8b
kind: run
differential: yes
stdout: "Base() x=10\nDerived(int) y=20 n=5\nDerived()\n"
```

```java
public class Main {
    public static void main(String[] args) {
        new Derived();
    }
}

class Base {
    int x = 10;

    Base() {
        System.out.println("Base() x=" + x);
    }
}

class Derived extends Base {
    int y = 20;

    Derived() {
        this(5);
        System.out.println("Derived()");
    }

    Derived(int n) {
        super();
        System.out.println("Derived(int) y=" + y + " n=" + n);
    }
}
```

```checks
outcome : Normal
```

### TC-O05 · Dynamic dispatch: the object's real class decides which method runs

```case
id: TC-O05
level: J8b
kind: run
differential: yes
stdout: "I say Woof\nI say Woof!\nI say ...\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Animal a = new Dog();
        System.out.println(a.describe());
        Animal p = new Puppy();
        System.out.println(p.describe());
        Animal plain = new Animal();
        System.out.println(plain.describe());
    }
}

class Animal {
    String sound() {
        return "...";
    }

    String describe() {
        return "I say " + sound();
    }
}

class Dog extends Animal {
    @Override
    String sound() {
        return "Woof";
    }
}

class Puppy extends Dog {
    @Override
    String sound() {
        return super.sound() + "!";
    }
}
```

```checks
outcome : Normal
```

### TC-O06 · Fields are not overridden: the declared type picks the field, the object picks the method

```case
id: TC-O06
level: J8b
kind: run
differential: yes
stdout: "parent child\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Parent p = new Child();
        System.out.println(p.name + " " + p.getName());
    }
}

class Parent {
    String name = "parent";

    String getName() {
        return name;
    }
}

class Child extends Parent {
    String name = "child";

    @Override
    String getName() {
        return name;
    }
}
```

```checks
outcome : Normal
```

### TC-O07 · Interface with a default method, abstract class, polymorphic array

```case
id: TC-O07
level: J8b
kind: run
differential: yes
stdout: "square area 4.0\narea 6.0\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Shape[] shapes = {new Square(2), new Rect(2, 3)};
        for (Shape s : shapes) {
            System.out.println(s.describe());
        }
    }
}

interface Shape {
    double area();

    default String describe() {
        return "area " + area();
    }
}

abstract class Named implements Shape {
    String name;

    Named(String name) {
        this.name = name;
    }

    @Override
    public String describe() {
        return name + " " + Shape.super.describe();
    }
}

class Square extends Named {
    double side;

    Square(double side) {
        super("square");
        this.side = side;
    }

    public double area() {
        return side * side;
    }
}

class Rect implements Shape {
    double w;
    double h;

    Rect(double w, double h) {
        this.w = w;
        this.h = h;
    }

    public double area() {
        return w * h;
    }
}
```

```checks
outcome : Normal
```

### TC-O08 · instanceof, downcast, and a wrong downcast

```case
id: TC-O08
level: J8b
kind: run
differential: yes
stdout: "fetching\nfalse\n"
```

```java
public class Main {
    public static void main(String[] args) {
        Animal a = new Dog();
        if (a instanceof Dog) {
            Dog d = (Dog) a;
            d.fetch();
        }
        Animal c = new Cat();
        System.out.println(c instanceof Dog);
        Dog bad = (Dog) c;
        System.out.println("never");
    }
}

class Animal {
}

class Dog extends Animal {
    void fetch() {
        System.out.println("fetching");
    }
}

class Cat extends Animal {
}
```

```checks
events line=10 : Throw(ClassCastException) | Unwind(main)
outcome : Uncaught ClassCastException
```

### TC-O12 · An overridden method called from the parent constructor sees the child's fields before they are initialized

```case
id: TC-O12
level: J8b
kind: run
differential: yes
stdout: "Child v=0\nChild v=7\n"
```

```java
public class Main {
    public static void main(String[] args) {
        new Child();
    }
}

class Base {
    Base() {
        show();
    }

    void show() {
        System.out.println("Base");
    }
}

class Child extends Base {
    int v = 7;

    Child() {
        super();
        show();
    }

    @Override
    void show() {
        System.out.println("Child v=" + v);
    }
}
```

```checks
outcome : Normal
```

### TC-E27 · Abstract classes, unimplemented interface methods, downcast without a cast

```case
id: TC-E27
level: J8b
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        Animal a = new Animal();
        Animal d = new Dog();
        Dog dog = d;
    }
}

abstract class Animal {
    abstract String sound();
}

class Dog extends Animal {
    String sound() {
        return "Woof";
    }
}

interface Flyer {
    void fly();
}

class Bird implements Flyer {
}
```

```checks
diag : COMPILE E020 line=3
diag : COMPILE E027 line=5
diag : COMPILE E021 line=23
```

javac reports (for reference only; the app shows its own plain-English message):

- line 3: Animal is abstract; cannot be instantiated
- line 5: incompatible types: Animal cannot be converted to Dog
- line 23: Bird is not abstract and does not override abstract method fly() in Flyer
