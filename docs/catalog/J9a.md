# Test catalog: J9a: lists, queues, sets, basic maps

Generated from programs that were compiled and run with JDK 21. Format: `docs/INTERPRETER_SPEC.md` section 9.

### TC-K01 · ArrayList basics; remove(int) removes by index, remove(Object) removes by value

```case
id: TC-K01
level: J9a
kind: run
differential: yes
stdout: "[10, 15, 20, 30]\n[10, 20] 2\n99 true 1\n"
```

```java
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>();
        list.add(10);
        list.add(20);
        list.add(30);
        list.add(1, 15);
        System.out.println(list);
        list.remove(1);
        list.remove(Integer.valueOf(30));
        System.out.println(list + " " + list.size());
        list.set(0, 99);
        System.out.println(list.get(0) + " " + list.contains(20) + " " + list.indexOf(20));
    }
}
```

```checks
var line=12 hit=1 : list=[10, 20, 30]
var line=13 hit=1 : list=[10, 20]
outcome : Normal
```

### TC-K02 · Removing during for-each throws; removing through the Iterator works

```case
id: TC-K02
level: J9a
kind: run
differential: yes
stdout: "[a, c]\n"
```

```java
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<String> names = new ArrayList<>();
        names.add("a");
        names.add("bb");
        names.add("c");
        names.add("dd");
        Iterator<String> it = names.iterator();
        while (it.hasNext()) {
            String n = it.next();
            if (n.length() == 2) {
                it.remove();
            }
        }
        System.out.println(names);
        names.add("e");
        for (String n : names) {
            if (n.equals("a")) {
                names.remove(n);
            }
        }
        System.out.println("never");
    }
}
```

```checks
outcome : Uncaught ConcurrentModificationException
```

### TC-K03 · HashMap basics: put returns the old value, get returns null for a missing key

Iteration order must equal real Java: bucket by bucket, and inside a bucket in insertion order.

```case
id: TC-K03
level: J9a
kind: run
differential: yes
stdout: "null\n3\n5 null 0\ntrue 3\n{apple=5, pear=1, fig=7}\napple=5\npear=1\nfig=7\napple pear fig \n"
```

```java
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> stock = new HashMap<>();
        System.out.println(stock.put("apple", 3));
        System.out.println(stock.put("apple", 5));
        stock.put("pear", 1);
        stock.put("fig", 7);
        System.out.println(stock.get("apple") + " " + stock.get("kiwi") + " " + stock.getOrDefault("kiwi", 0));
        System.out.println(stock.containsKey("pear") + " " + stock.size());
        System.out.println(stock);
        for (Map.Entry<String, Integer> e : stock.entrySet()) {
            System.out.println(e.getKey() + "=" + e.getValue());
        }
        for (String k : stock.keySet()) {
            System.out.print(k + " ");
        }
        System.out.println();
        int n = stock.get("kiwi");
    }
}
```

```checks
outcome : Uncaught NullPointerException
```

### TC-K07 · HashSet keeps one copy; its order comes from the buckets, not from insertion

17 and 1 land in the same bucket (17 & 15 == 1), so 17 prints right after 1.

```case
id: TC-K07
level: J9a
kind: run
differential: yes
stdout: "true\nfalse\n[1, 3, 5]\n[1, 17, 3, 5]\ntrue 4\n[apple, pear, fig]\n"
```

```java
import java.util.HashSet;
import java.util.Set;

public class Main {
    public static void main(String[] args) {
        Set<Integer> s = new HashSet<>();
        System.out.println(s.add(5));
        s.add(1);
        s.add(3);
        System.out.println(s.add(5));
        System.out.println(s);
        s.add(17);
        System.out.println(s);
        System.out.println(s.contains(3) + " " + s.size());
        Set<String> words = new HashSet<>();
        words.add("pear");
        words.add("apple");
        words.add("pear");
        words.add("fig");
        System.out.println(words);
    }
}
```

```checks
outcome : Normal
```

### TC-K08 · Deque as a stack (LIFO) and Queue (FIFO)

```case
id: TC-K08
level: J9a
kind: run
differential: yes
stdout: "3 3 2 1\na b 1\nb null\n[1] [] true\n"
```

```java
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedList;
import java.util.Queue;

public class Main {
    public static void main(String[] args) {
        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(1);
        stack.push(2);
        stack.push(3);
        System.out.println(stack.peek() + " " + stack.pop() + " " + stack.pop() + " " + stack.size());
        Queue<String> q = new LinkedList<>();
        q.offer("a");
        q.offer("b");
        System.out.println(q.poll() + " " + q.peek() + " " + q.size());
        System.out.println(q.poll() + " " + q.poll());
        System.out.println(stack + " " + q + " " + q.isEmpty());
    }
}
```

```checks
outcome : Normal
```

### TC-K11 · Counting characters with a map

```case
id: TC-K11
level: J9a
kind: run
differential: yes
stdout: "{a=3, b=1, n=2}\n"
```

```java
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        String word = "banana";
        Map<Character, Integer> freq = new HashMap<>();
        for (char c : word.toCharArray()) {
            freq.put(c, freq.getOrDefault(c, 0) + 1);
        }
        System.out.println(freq);
    }
}
```

```checks
count line=9 event=Op : 6
outcome : Normal
```

### TC-K12 · Integer objects in a list: == compares references

```case
id: TC-K12
level: J9a
kind: run
differential: yes
stdout: "false\ntrue\ntrue\n"
```

```java
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<Integer> big = new ArrayList<>();
        big.add(1000);
        big.add(1000);
        System.out.println(big.get(0) == big.get(1));
        System.out.println(big.get(0).equals(big.get(1)));
        List<Integer> small = new ArrayList<>();
        small.add(100);
        small.add(100);
        System.out.println(small.get(0) == small.get(1));
    }
}
```

```checks
outcome : Normal
```
