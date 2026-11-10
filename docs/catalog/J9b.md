# Test catalog: J9b: hashing internals, ordering, sorting

Generated from programs that were compiled and run with JDK 21. Format: `docs/INTERPRETER_SPEC.md` section 9.

### TC-K04 · Two different keys with the same hashCode share a bucket

hash 2112 spreads to 2112; 2112 & 15 = 0. Both keys go to bucket 0; "BB" is second in the chain.

```case
id: TC-K04
level: J9b
kind: run
differential: yes
stdout: "2112 2112\n3 2 2\n{Aa=3, BB=2}\n"
```

```java
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        System.out.println("Aa".hashCode() + " " + "BB".hashCode());
        m.put("Aa", 1);
        m.put("BB", 2);
        m.put("Aa", 3);
        System.out.println(m.get("Aa") + " " + m.get("BB") + " " + m.size());
        System.out.println(m);
    }
}
```

```checks
chain line=9 event=Op hit=1 : m[0]=2
chain line=10 event=Op hit=1 : m[0]=2
bucketcount line=9 event=Op hit=1 : m=16
outcome : Normal
```

### TC-K05 · The table doubles when the 13th entry goes in

Capacity 16, load factor 0.75, threshold 12. The put that makes size 13 resizes to 32 buckets.

```case
id: TC-K05
level: J9b
kind: run
differential: yes
stdout: "13\n{0=v0, 32=y, 1=v1, 2=v2, 3=v3, 4=v4, 5=v5, 6=v6, 7=v7, 8=v8, 9=v9, 10=v10, 11=v11, 12=v12, 16=x}\n"
```

```java
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> m = new HashMap<>();
        for (int i = 0; i < 13; i++) {
            m.put(i, "v" + i);
        }
        System.out.println(m.size());
        m.put(16, "x");
        m.put(32, "y");
        System.out.println(m);
    }
}
```

```checks
bucketcount line=8 event=Op hit=12 : m=16
bucketcount line=8 event=Op hit=13 : m=32
outcome : Normal
```

### TC-K06 · A key class without equals and hashCode cannot be found again

```case
id: TC-K06
level: J9b
kind: run
differential: yes
stdout: "null\ntwo\none\n1 2\n"
```

```java
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<Key, String> m = new HashMap<>();
        m.put(new Key(1), "one");
        System.out.println(m.get(new Key(1)));
        Key k = new Key(2);
        m.put(k, "two");
        System.out.println(m.get(k));
        Map<GoodKey, String> g = new HashMap<>();
        g.put(new GoodKey(1), "one");
        System.out.println(g.get(new GoodKey(1)));
        g.put(new GoodKey(1), "uno");
        System.out.println(g.size() + " " + m.size());
    }
}

class Key {
    int id;

    Key(int id) {
        this.id = id;
    }
}

class GoodKey {
    int id;

    GoodKey(int id) {
        this.id = id;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof GoodKey)) return false;
        return id == ((GoodKey) o).id;
    }

    @Override
    public int hashCode() {
        return id;
    }
}
```

```checks
outcome : Normal
```

### TC-K09 · Sorting objects with Comparable and with a Comparator class; the sort is stable

```case
id: TC-K09
level: J9b
kind: run
differential: yes
stdout: "[Amy(25), Zed(30), Bob(30)]\n[Amy(25), Bob(30), Zed(30)]\n[1, 2, 3] 3\n"
```

```java
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<Person> people = new ArrayList<>();
        people.add(new Person("Zed", 30));
        people.add(new Person("Amy", 25));
        people.add(new Person("Bob", 30));
        Collections.sort(people);
        System.out.println(people);
        Collections.sort(people, new ByName());
        System.out.println(people);
        List<Integer> nums = new ArrayList<>();
        nums.add(3);
        nums.add(1);
        nums.add(2);
        Collections.sort(nums);
        System.out.println(nums + " " + Collections.max(nums));
    }
}

class Person implements Comparable<Person> {
    String name;
    int age;

    Person(String name, int age) {
        this.name = name;
        this.age = age;
    }

    @Override
    public int compareTo(Person other) {
        return age - other.age;
    }

    @Override
    public String toString() {
        return name + "(" + age + ")";
    }
}

class ByName implements Comparator<Person> {
    @Override
    public int compare(Person a, Person b) {
        return a.name.compareTo(b.name);
    }
}
```

```checks
outcome : Normal
```

### TC-K10 · TreeMap sorts by key, LinkedHashMap keeps insertion order, HashMap follows its buckets

```case
id: TC-K10
level: J9b
kind: run
differential: yes
stdout: "{apple=1, banana=0, cherry=2}\n{banana=0, apple=1, cherry=2}\n{banana=0, apple=1, cherry=2}\napple cherry\n"
```

```java
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

public class Main {
    public static void main(String[] args) {
        TreeMap<String, Integer> tree = new TreeMap<>();
        Map<String, Integer> linked = new LinkedHashMap<>();
        Map<String, Integer> hash = new HashMap<>();
        String[] keys = {"banana", "apple", "cherry"};
        for (int i = 0; i < keys.length; i++) {
            tree.put(keys[i], i);
            linked.put(keys[i], i);
            hash.put(keys[i], i);
        }
        System.out.println(tree);
        System.out.println(linked);
        System.out.println(hash);
        System.out.println(tree.firstKey() + " " + tree.lastKey());
    }
}
```

```checks
outcome : Normal
```
