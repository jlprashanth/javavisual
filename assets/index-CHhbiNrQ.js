(function(){let e=document.createElement(`link`).relList;if(e&&e.supports&&e.supports(`modulepreload`))return;for(let e of document.querySelectorAll(`link[rel="modulepreload"]`))t(e);new MutationObserver(e=>{for(let n of e)if(n.type===`childList`)for(let e of n.addedNodes)e.tagName===`LINK`&&e.rel===`modulepreload`&&t(e)}).observe(document,{childList:!0,subtree:!0});function t(e){var t;if(e.ep)return;e.ep=!0;let n=(t={},e.integrity&&(t.integrity=e.integrity),e.referrerPolicy&&(t.referrerPolicy=e.referrerPolicy),t.credentials=e.crossOrigin===`use-credentials`?`include`:e.crossOrigin===`anonymous`?`omit`:`same-origin`,t);fetch(e.href,n)}})();var e=new Worker(new URL(new URL(`worker-DE10x3vt.js`,import.meta.url).href,``+import.meta.url),{type:`module`}),t=new Map,n=0,r,i,a=new Promise((e,t)=>{r=e,i=t});e.onmessage=e=>{let n=e.data;if(`ready`in n)return r();let i=t.get(n.id);t.delete(n.id),`failure`in n?i?.fail(Error(n.failure)):i?.done(n)},e.onerror=e=>{let n=Error(`The engine stopped: ${e.message||`it could not be loaded`}`);i(n);for(let e of t.values())e.fail(n);t.clear()};async function o(r,i,o){await a;let s=++n;return new Promise((n,a)=>{t.set(s,{done:n,fail:a}),e.postMessage({id:s,language:r,call:i,args:o})})}async function s(e,t,...n){let{json:r,ms:i,tries:a}=await o(e,t,n),s=JSON.parse(r);if(s.error)throw Error(s.error);return{...s,ms:i,tries:a}}var c={load:e=>o(e,`load`,[]),watch:e=>s(`java`,`watch`,e),writeInfo:e=>s(`java`,`writeInfo`,e),gradeWrite:(e,t,n)=>s(`java`,`gradeWrite`,e,t,n),gradeBug:(e,t,n)=>s(e,`gradeBug`,t,n)};function l(e,t={},...n){let r=document.createElement(e);for(let[e,n]of Object.entries(t))r.setAttribute(e,n);for(let e of n)e!=null&&r.append(e);return r}var u=`{
  "schema": 1,
  "id": "java-s02-l03",
  "language": "java",
  "stage": 2,
  "day": 15,
  "title": "for: the same loop on one line",
  "goal": "Read a for loop's header in order: start, check, body, update.",
  "minutes": 25,
  "warmup": {
    "lesson": "java-s02-l02",
    "item": "p1"
  },
  "watch": [
    {
      "id": "w1",
      "title": "A while loop that counts",
      "program": {
        "frame": "body",
        "code": [
          "int i = 1;",
          "while (i <= 3) {",
          "    System.out.println(i);",
          "    i++;",
          "}"
        ]
      },
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 4,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 3
          },
          "text": "Start, check and update sit on three different lines."
        },
        {
          "at": {
            "line": 6
          },
          "text": "The update is the last line of the body."
        }
      ]
    },
    {
      "id": "w2",
      "title": "The same loop as a for",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 1; i <= 3; i++) {",
          "    System.out.println(i);",
          "}"
        ]
      },
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 3,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 3,
            "event": "Declare"
          },
          "text": "Start: i is 1. This part runs once, before anything else."
        },
        {
          "at": {
            "line": 3,
            "event": "Condition",
            "hit": 1
          },
          "text": "Check: 1 <= 3 is true, so the body runs."
        },
        {
          "at": {
            "line": 3,
            "event": "Assign",
            "hit": 1
          },
          "text": "Update: i++ runs after the body, then the check comes again."
        },
        {
          "at": {
            "line": 3,
            "event": "Condition",
            "hit": 4
          },
          "text": "4 <= 3 is false. The loop ends."
        }
      ]
    },
    {
      "id": "w3",
      "title": "A for loop that is false at once",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 5; i <= 3; i++) {",
          "    System.out.println(i);",
          "}",
          "System.out.println(\\"end\\");"
        ]
      },
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 3,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 3,
            "event": "Condition",
            "hit": 1
          },
          "text": "5 <= 3 is false. No body and no update."
        },
        {
          "at": {
            "line": 6
          },
          "text": "The program carries on after the loop."
        }
      ]
    }
  ],
  "takeaways": [
    "A for header holds the start, the check and the update. They run in the order: start once, check, body, update, check.",
    "When the check is false the first time, the body and the update never run.",
    "A counter declared in the header exists only inside the loop."
  ],
  "predict": [
    {
      "id": "p1",
      "prompt": "What does this print?",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 0; i < 3; i++) {",
          "    System.out.println(i);",
          "}"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "choice",
      "wrong": [
        {
          "answer": "1\\n2\\n3",
          "why": "The start is i = 0, so the first number printed is 0.",
          "replay": {
            "line": 3,
            "event": "Declare"
          }
        },
        {
          "answer": "0\\n1\\n2\\n3",
          "why": "The check 3 < 3 is false, so 3 is never printed.",
          "replay": {
            "line": 3,
            "event": "Condition",
            "hit": 4
          }
        }
      ],
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 3,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "review": "w2",
      "warmupOk": true
    },
    {
      "id": "p2",
      "prompt": "How many times is the check run?",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 1; i <= 3; i++) {",
          "    System.out.println(i);",
          "}"
        ]
      },
      "ask": {
        "kind": "count",
        "line": 3,
        "event": "Condition"
      },
      "input": "text",
      "wrong": [
        {
          "answer": "3",
          "why": "The check runs once more than the body: the last check is the false one that ends the loop.",
          "replay": {
            "line": 3,
            "event": "Condition",
            "hit": 4
          }
        },
        {
          "answer": "5",
          "why": "The start is not a check. There are three true checks and one false one.",
          "replay": {
            "line": 3,
            "event": "Condition",
            "hit": 1
          }
        }
      ],
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 3,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "review": "w2",
      "warmupOk": true
    },
    {
      "id": "p3",
      "prompt": "What does this print?",
      "program": {
        "frame": "body",
        "code": [
          "int total = 0;",
          "for (int i = 1; i <= 3; i++) {",
          "    total = total + i * i;",
          "}",
          "System.out.println(total);"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "text",
      "wrong": [
        {
          "answer": "6",
          "why": "That adds i. The line adds i * i, the square, in every round.",
          "replay": {
            "line": 5,
            "hit": 1
          }
        },
        {
          "answer": "9",
          "why": "total keeps what it had. 9 is only the last square, and 1 and 4 are added to it.",
          "replay": {
            "line": 5,
            "hit": 3
          }
        }
      ],
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 4,
          "columns": [
            "i",
            "total"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "review": "w2",
      "warmupOk": true
    }
  ],
  "trace": [
    {
      "id": "t1",
      "prompt": "One row each time line 4 has run. Write i and the output line right after it.",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 1; i <= 4; i++) {",
          "    System.out.print(i * 3 + \\" \\");",
          "}",
          "System.out.println();"
        ]
      },
      "rows": {
        "line": 4
      },
      "columns": [
        {
          "var": "i"
        },
        {
          "out": "line"
        }
      ],
      "given": [
        [
          0,
          0
        ],
        [
          0,
          1
        ]
      ],
      "columnWhy": {
        "i": "The update i++ runs after the body, so during the body i is still this round's value.",
        "out": "The line holds every number printed so far, not only this round's."
      },
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 3,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ]
    }
  ],
  "fix": {
    "story": "This should print n lines like 4 x 4 = 16, for the numbers 1 to n. It prints one line too few.",
    "mode": "body",
    "code": [
      "for (int i = 1; i < n; i++) {",
      "    System.out.println(i + \\" x \\" + i + \\" = \\" + i * i);",
      "}"
    ],
    "fixed": [
      "for (int i = 1; i <= n; i++) {",
      "    System.out.println(i + \\" x \\" + i + \\" = \\" + i * i);",
      "}"
    ],
    "tests": [
      {
        "id": "f1",
        "given": [
          "int n = 4;"
        ]
      },
      {
        "id": "f2",
        "given": [
          "int n = 1;"
        ]
      },
      {
        "id": "f3",
        "given": [
          "int n = 7;"
        ]
      }
    ],
    "bugWhy": "The check i < n is false when i is n, so the last line was never printed. Use <= to include n.",
    "viz": [
      {
        "type": "charGrid"
      }
    ]
  },
  "write": {
    "mode": "body",
    "prompt": [
      "n is a whole number.",
      "Print its multiplication table: ten lines.",
      "Each line is n x i = product, for i = 1 to 10.",
      "Example: 7 x 3 = 21"
    ],
    "tests": [
      {
        "id": "t1",
        "given": [
          "int n = 7;"
        ],
        "example": true
      },
      {
        "id": "t2",
        "given": [
          "int n = 1;"
        ]
      },
      {
        "id": "t3",
        "given": [
          "int n = 0;"
        ],
        "edge": "zero"
      },
      {
        "id": "t4",
        "given": [
          "int n = -3;"
        ],
        "edge": "negative"
      },
      {
        "id": "t5",
        "given": [
          "int n = 12;"
        ]
      }
    ],
    "solution": [
      "for (int i = 1; i <= 10; i++) {",
      "    System.out.println(n + \\" x \\" + i + \\" = \\" + n * i);",
      "}"
    ],
    "mutants": [
      {
        "id": "stops-at-9",
        "line": 1,
        "find": "i <= 10",
        "replace": "i < 10",
        "why": "The tenth line is missing. The loop must still run when i is 10."
      },
      {
        "id": "starts-at-0",
        "line": 1,
        "find": "int i = 1",
        "replace": "int i = 0",
        "why": "The table begins with a line for 0. It must begin with 1."
      },
      {
        "id": "factors-swapped",
        "line": 2,
        "find": "n + \\" x \\" + i",
        "replace": "i + \\" x \\" + n",
        "why": "The line starts with i, not n. The table of n has n first."
      }
    ],
    "hints": [
      "Use a for loop with i from 1 to 10. In each round print n, i and their product on one line.",
      "n is 7. i goes 1, 2, up to 10, one line each. For i = 3 the line is 7 x 3 = 21: n, then x, then i, then =, then 7 times 3. The first line is 7 x 1 = 7 and the last is 7 x 10 = 70."
    ],
    "viz": [
      {
        "type": "charGrid"
      }
    ]
  }
}
`,d=`{
  "schema": 1,
  "language": "java",
  "rules": [
    { "id": "crash-arithmetic", "text": "A whole number was divided by zero. Look at the value of the divisor at this step." },
    { "id": "crash-index", "text": "Index {index} does not exist. The last valid index is {last}." },
    { "id": "crash-null", "text": "{name} is null here, so there is no object to use." },
    { "id": "crash-stack", "text": "{function} kept calling itself and never reached a case that stops." },
    { "id": "crash-other", "text": "The program stopped with {exception}. Step back to see what led to it." },
    { "id": "infinite-loop", "text": "{condition} never becomes false. Nothing in the loop changes it." },
    { "id": "nothing-printed", "text": "Your code printed nothing. Check that a print statement is reached." },
    { "id": "output-stops-early", "text": "The start is right, but your output stops too soon. A loop ends early or a print is missing." },
    { "id": "output-too-long", "text": "Everything expected is there, but your code prints more after it.", "loopText": "Everything expected is there, but your code prints more after it. A loop runs too long." },
    { "id": "extra-line-breaks", "text": "The characters are right, but there are too many line breaks. Look at where println runs." },
    { "id": "missing-line-breaks", "text": "The characters are right, but line breaks are missing. Look at where println should run." },
    { "id": "spacing-only", "text": "Only the spaces differ. Compare the spaces in your output with the expected output." },
    { "id": "case-only", "text": "Only capital and small letters differ. Check the spelling of your text." },
    { "id": "integer-division", "text": "A fraction was cut off. Dividing two whole numbers gives a whole number." },
    { "id": "prints-instead-of-returns", "text": "{call} needs a value back. Your method prints instead of returning." },
    { "id": "no-such-function", "text": "{call} was not found. Check the name of your method." },
    { "id": "wrong-parameters", "text": "{call} does not fit the parameters of your method. Check how many there are and their types." },
    { "id": "not-static", "text": "{call} is called from main, which is static. Your method must be static too." },
    { "id": "wrong-return-type", "text": "{call} gives back a different kind of value than the test needs. Check the return type." },
    { "id": "input-variable-missing", "text": "main must declare a variable named {name} and give it a starting value." },
    { "id": "no-such-method", "text": "{call} needs a method that your class does not have. Check the name of the method and which class it is in." },
    { "id": "no-such-field", "text": "{call} needs a field that your class does not have. Check the name of the field and which class it is in." },
    { "id": "no-such-class", "text": "{call} needs a class that was not found. Check the name of your class." },
    { "id": "wrong-constructor", "text": "{call} makes an object with values that no constructor of yours takes. Check how many there are and their types." },
    { "id": "private-member", "text": "{call} uses something that is private. The test is outside your class, so it cannot reach it." },
    { "id": "not-a-kind-of", "text": "{call} needs one of your classes to be a kind of another. Check extends and implements." }
  ]
}
`,f=[{name:`Day 19`,language:`java`,lesson:`{
  "schema": 1,
  "id": "java-s02-l07",
  "language": "java",
  "stage": 2,
  "day": 19,
  "title": "continue: skipping one round",
  "goal": "Skip the rest of a round with continue, and keep the loop moving.",
  "minutes": 25,
  "warmup": {
    "lesson": "java-s02-l06",
    "item": "p1"
  },
  "watch": [
    {
      "id": "w1",
      "title": "Skipping the even numbers",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 1; i <= 6; i++) {",
          "    if (i % 2 == 0) {",
          "        continue;",
          "    }",
          "    System.out.println(i);",
          "}"
        ]
      },
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 3,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 7,
            "event": "Print",
            "hit": 1
          },
          "text": "i is 1. It is not skipped, so it is printed."
        },
        {
          "at": {
            "line": 5,
            "event": "Jump",
            "hit": 1
          },
          "text": "i is 2 and 2 % 2 is 0. continue ends this round. The print is skipped."
        },
        {
          "at": {
            "line": 3,
            "event": "Condition",
            "hit": 3
          },
          "text": "The i++ of the for loop still ran. i is 3, and the next round starts."
        }
      ]
    },
    {
      "id": "w2",
      "title": "The while version: update first",
      "program": {
        "frame": "body",
        "code": [
          "int i = 0;",
          "while (i < 6) {",
          "    i++;",
          "    if (i % 2 == 0) {",
          "        continue;",
          "    }",
          "    System.out.println(i);",
          "}"
        ]
      },
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 4,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 6,
            "event": "Condition",
            "hit": 1
          },
          "text": "i++ comes first, so i is already 1 here."
        },
        {
          "at": {
            "line": 7,
            "event": "Jump",
            "hit": 1
          },
          "text": "i is 2. continue jumps back to the while check. i++ already ran."
        },
        {
          "at": {
            "line": 4,
            "event": "Condition",
            "hit": 7
          },
          "text": "i is 6. 6 < 6 is false. The loop ends."
        }
      ]
    },
    {
      "id": "w3",
      "title": "The while version: update last",
      "program": {
        "frame": "body",
        "code": [
          "int i = 1;",
          "while (i <= 6) {",
          "    if (i % 2 == 0) {",
          "        continue;",
          "    }",
          "    System.out.println(i);",
          "    i++;",
          "}"
        ],
        "ends": "limit"
      },
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 4,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 8,
            "event": "Print",
            "hit": 1
          },
          "text": "i is 1. It is printed, then i++ makes i 2."
        },
        {
          "at": {
            "line": 6,
            "event": "Jump",
            "hit": 1
          },
          "text": "i is 2. continue skips i++, which is below it. i stays 2."
        },
        {
          "at": {
            "line": 4,
            "event": "Condition",
            "hit": 3
          },
          "text": "i is still 2. Nothing can change it now. The loop never ends."
        }
      ]
    }
  ],
  "takeaways": [
    "continue skips the rest of this round. The loop itself goes on.",
    "In a for loop the update still runs after continue.",
    "In a while loop nothing runs by itself. Change the variable before continue."
  ],
  "predict": [
    {
      "id": "p1",
      "prompt": "What does this print?",
      "program": {
        "frame": "body",
        "code": [
          "for (int i = 1; i <= 5; i++) {",
          "    if (i == 3) {",
          "        continue;",
          "    }",
          "    System.out.println(i);",
          "}"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "choice",
      "wrong": [
        {
          "answer": "1\\n2",
          "why": "That is what break does. continue skips only round 3. The loop goes on with 4 and 5.",
          "replay": {
            "line": 5,
            "event": "Jump"
          }
        },
        {
          "answer": "1\\n2\\n3\\n4\\n5",
          "why": "continue skips the print in the round where i is 3. So 3 is not printed.",
          "replay": {
            "line": 5,
            "event": "Jump"
          }
        }
      ],
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 3,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "review": "w1",
      "warmupOk": true
    },
    {
      "id": "p2",
      "prompt": "What does sum hold at the end?",
      "program": {
        "frame": "body",
        "code": [
          "int sum = 0;",
          "for (int i = 1; i <= 5; i++) {",
          "    if (i % 2 == 1) {",
          "        continue;",
          "    }",
          "    sum += i;",
          "}"
        ]
      },
      "ask": {
        "kind": "variable",
        "name": "sum"
      },
      "input": "text",
      "wrong": [
        {
          "answer": "15",
          "why": "In rounds 1, 3 and 5 continue skips sum += i. Only 2 and 4 are added.",
          "replay": {
            "line": 6,
            "event": "Jump"
          }
        },
        {
          "answer": "9",
          "why": "i % 2 == 1 is true for odd i, and those rounds are skipped. The even numbers are added.",
          "replay": {
            "line": 5,
            "event": "Condition",
            "hit": 1
          }
        }
      ],
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 4,
          "columns": [
            "i",
            "sum"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "review": "w1",
      "warmupOk": true
    },
    {
      "id": "p3",
      "prompt": "What does this print?",
      "program": {
        "frame": "body",
        "code": [
          "int i = 0;",
          "while (i < 5) {",
          "    i++;",
          "    if (i == 2) {",
          "        continue;",
          "    }",
          "    System.out.println(i);",
          "}"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "choice",
      "wrong": [
        {
          "answer": "1",
          "why": "continue does not end the loop. The while check runs again, and the rounds for 3, 4 and 5 follow.",
          "replay": {
            "line": 7,
            "event": "Jump"
          }
        },
        {
          "answer": "0\\n1\\n3\\n4",
          "why": "i++ runs before the if and before the print. The first number printed is 1, not 0.",
          "replay": {
            "line": 9,
            "event": "Print",
            "hit": 1
          }
        }
      ],
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 4,
          "columns": [
            "i"
          ]
        },
        {
          "type": "charGrid"
        }
      ],
      "review": "w2",
      "warmupOk": false
    }
  ],
  "trace": [
    {
      "id": "t1",
      "prompt": "One row each time line 6 runs. Write i, skip and total right after it runs.",
      "program": {
        "frame": "body",
        "code": [
          "int total = 0;",
          "for (int i = 1; i <= 6; i++) {",
          "    boolean skip = i % 2 == 0;",
          "    if (skip) {",
          "        continue;",
          "    }",
          "    total += i;",
          "}"
        ]
      },
      "rows": {
        "line": 6
      },
      "columns": [
        {
          "var": "i"
        },
        {
          "var": "skip"
        },
        {
          "var": "total"
        }
      ],
      "given": [
        [
          0,
          0
        ],
        [
          0,
          1
        ],
        [
          0,
          2
        ]
      ],
      "columnWhy": {
        "skip": "skip is true when i is even. Then continue skips total += i.",
        "total": "total changes only in a round that is not skipped. A skipped round leaves it as it was."
      },
      "viz": [
        {
          "type": "iterationTable",
          "loopLine": 4,
          "columns": [
            "i",
            "skip",
            "total"
          ]
        },
        {
          "type": "charGrid"
        }
      ]
    }
  ],
  "fix": {
    "story": "This should count the numbers from 1 to n that are not multiples of 5. It never finishes.",
    "mode": "body",
    "code": [
      "int count = 0;",
      "int i = 0;",
      "while (i < n) {",
      "    if (i % 5 == 0) {",
      "        continue;",
      "    }",
      "    count++;",
      "    i++;",
      "}",
      "System.out.println(count);"
    ],
    "fixed": [
      "int count = 0;",
      "int i = 0;",
      "while (i < n) {",
      "    i++;",
      "    if (i % 5 == 0) {",
      "        continue;",
      "    }",
      "    count++;",
      "}",
      "System.out.println(count);"
    ],
    "tests": [
      {
        "id": "f1",
        "given": [
          "int n = 10;"
        ]
      },
      {
        "id": "f2",
        "given": [
          "int n = 4;"
        ]
      },
      {
        "id": "f3",
        "given": [
          "int n = 12;"
        ]
      }
    ],
    "bugWhy": "i++ was below continue, so a skipped round never changed i. Move i++ above the if.",
    "viz": [
      {
        "type": "charGrid"
      }
    ]
  },
  "write": {
    "mode": "body",
    "prompt": [
      "n is a whole number, 0 or more.",
      "Print the numbers from 1 to n that are not",
      "multiples of 3. Use one line, with a space",
      "between the numbers. Then end the line."
    ],
    "tests": [
      {
        "id": "t1",
        "given": [
          "int n = 10;"
        ],
        "example": true
      },
      {
        "id": "t2",
        "given": [
          "int n = 0;"
        ],
        "edge": "nothing to print"
      },
      {
        "id": "t3",
        "given": [
          "int n = 1;"
        ]
      },
      {
        "id": "t4",
        "given": [
          "int n = 3;"
        ],
        "edge": "ends on a skipped number"
      }
    ],
    "solution": [
      "String line = \\"\\";",
      "for (int i = 1; i <= n; i++) {",
      "    if (i % 3 == 0) {",
      "        continue;",
      "    }",
      "    if (line.length() > 0) {",
      "        line += \\" \\";",
      "    }",
      "    line += i;",
      "}",
      "System.out.println(line);"
    ],
    "mutants": [
      {
        "id": "break-not-continue",
        "line": 4,
        "find": "continue;",
        "replace": "break;",
        "why": "The loop stops at the first multiple of 3. Only the rest of that round should be skipped."
      },
      {
        "id": "skips-evens",
        "line": 3,
        "find": "i % 3",
        "replace": "i % 2",
        "why": "The even numbers are skipped, not the multiples of 3. Check the number you divide by."
      },
      {
        "id": "only-multiples",
        "line": 3,
        "find": "== 0",
        "replace": "!= 0",
        "why": "Only the multiples of 3 are printed. continue must skip them, not keep them."
      }
    ],
    "hints": [
      "Go through 1 to n. When i is a multiple of 3, skip the round. Otherwise add i to the line.",
      "n is 7. 1 and 2 are printed. 3 is a multiple of 3, so that round is skipped. 4 and 5 are printed, 6 is skipped, 7 is printed. The line is 1 2 4 5 7, and then it ends."
    ],
    "viz": [
      {
        "type": "charGrid"
      }
    ]
  }
}
`,feedback:d,headline:`The program did not stop.`,step:10},{name:`Day 78`,language:`java`,lesson:`{
  "schema": 1,
  "id": "java-s05-l16",
  "language": "java",
  "stage": 5,
  "day": 78,
  "title": "When the base case is wrong",
  "goal": "Tell whether the steps of a recursion reach the base case, and write one that does.",
  "minutes": 25,
  "warmup": {
    "lesson": "java-s05-l15",
    "item": "p1"
  },
  "watch": [
    {
      "id": "w1",
      "title": "Steps of 2 from 6 land on 0",
      "program": {
        "frame": "file",
        "code": [
          "public class Main {",
          "    static void skip(int n) {",
          "        if (n == 0) {",
          "            return;",
          "        }",
          "        System.out.print(n + \\" \\");",
          "        skip(n - 2);",
          "    }",
          "",
          "    public static void main(String[] args) {",
          "        skip(6);",
          "        System.out.println();",
          "    }",
          "}"
        ]
      },
      "viz": [
        {
          "type": "stackFrames"
        },
        {
          "type": "callTree"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 4,
            "hit": 1
          },
          "text": "6, 4, 2, then 0: steps of 2 from 6 land exactly on the base case."
        }
      ]
    },
    {
      "id": "w2",
      "title": "One change: from 5 the calls never stop",
      "program": {
        "frame": "file",
        "code": [
          "public class Main {",
          "    static void skip(int n) {",
          "        if (n == 0) {",
          "            return;",
          "        }",
          "        System.out.print(n + \\" \\");",
          "        skip(n - 2);",
          "    }",
          "",
          "    public static void main(String[] args) {",
          "        skip(5);",
          "        System.out.println();",
          "    }",
          "}"
        ],
        "ends": "limit"
      },
      "viz": [
        {
          "type": "stackFrames"
        },
        {
          "type": "callTree"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 3,
            "hit": 3
          },
          "text": "n is 1, and 1 is not 0, so it calls again with -1."
        },
        {
          "at": {
            "line": 2,
            "hit": 4
          },
          "text": "n is -1: the calls have jumped over 0. n == 0 will never be true now."
        },
        {
          "at": {
            "line": 2,
            "hit": "last"
          },
          "text": "The frames keep piling up. Java stops a run like this with StackOverflowError when the stack is full."
        }
      ]
    },
    {
      "id": "w3",
      "title": "One change: n <= 0 catches -1",
      "program": {
        "frame": "file",
        "code": [
          "public class Main {",
          "    static void skip(int n) {",
          "        if (n <= 0) {",
          "            return;",
          "        }",
          "        System.out.print(n + \\" \\");",
          "        skip(n - 2);",
          "    }",
          "",
          "    public static void main(String[] args) {",
          "        skip(5);",
          "        System.out.println();",
          "    }",
          "}"
        ]
      },
      "viz": [
        {
          "type": "stackFrames"
        },
        {
          "type": "callTree"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 4,
            "hit": 1
          },
          "text": "n is -1, and -1 <= 0 is true. n <= 0 catches 0 and every number below it."
        }
      ]
    }
  ],
  "takeaways": [
    "Steps that jump over the base case never stop: the stack fills up and Java ends the run with StackOverflowError.",
    "A base case such as n <= 0 catches 0 and every number below it.",
    "A method can have two recursive cases, chosen by an if."
  ],
  "predict": [
    {
      "id": "p1",
      "prompt": "What does this print?",
      "program": {
        "frame": "file",
        "code": [
          "public class Main {",
          "    static int f(int n) {",
          "        if (n <= 0) {",
          "            return 0;",
          "        }",
          "        return n + f(n - 2);",
          "    }",
          "",
          "    public static void main(String[] args) {",
          "        System.out.println(f(7));",
          "    }",
          "}"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "choice",
      "wrong": [
        {
          "answer": "StackOverflowError",
          "why": "n <= 0 is true for -1 as well, so the calls stop at f(-1), which gives back 0.",
          "replay": {
            "line": 4,
            "hit": 1
          }
        },
        {
          "answer": "15",
          "why": "7 + 5 + 3 + 1 = 16, and f(-1) adds 0.",
          "replay": {
            "line": 6,
            "hit": 4
          }
        }
      ],
      "viz": [
        {
          "type": "stackFrames"
        },
        {
          "type": "callTree"
        }
      ],
      "review": "w3",
      "warmupOk": false
    },
    {
      "id": "p2",
      "prompt": "What does this print?",
      "program": {
        "frame": "file",
        "code": [
          "public class Main {",
          "    static int g(int n) {",
          "        if (n == 0) {",
          "            return 0;",
          "        }",
          "        return 1 + g(n - 2);",
          "    }",
          "",
          "    public static void main(String[] args) {",
          "        System.out.println(g(8));",
          "    }",
          "}"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "choice",
      "wrong": [
        {
          "answer": "StackOverflowError",
          "why": "8, 6, 4, 2, 0: steps of 2 from an even number land on 0, so the base case is reached.",
          "replay": {
            "line": 4,
            "hit": 1
          }
        },
        {
          "answer": "20",
          "why": "Each call adds 1, not n: one for each of 8, 6, 4 and 2.",
          "replay": {
            "line": 6,
            "hit": 4
          }
        }
      ],
      "viz": [
        {
          "type": "stackFrames"
        },
        {
          "type": "callTree"
        }
      ],
      "review": "w1",
      "warmupOk": true
    }
  ],
  "trace": [
    {
      "id": "t1",
      "prompt": "One row each time path starts (line 2). Write n and step for that call.",
      "program": {
        "frame": "file",
        "code": [
          "public class Main {",
          "    static void path(int n, int step) {",
          "        if (n == 1) {",
          "            System.out.println(step + \\" steps\\");",
          "            return;",
          "        }",
          "        if (n % 2 == 0) {",
          "            path(n / 2, step + 1);",
          "        } else {",
          "            path(n + 1, step + 1);",
          "        }",
          "    }",
          "",
          "    public static void main(String[] args) {",
          "        path(11, 0);",
          "    }",
          "}"
        ]
      },
      "rows": {
        "line": 2
      },
      "columns": [
        {
          "var": "n"
        },
        {
          "var": "step"
        }
      ],
      "given": [
        [
          0,
          0
        ],
        [
          0,
          1
        ]
      ],
      "columnWhy": {
        "n": "An even n is halved, an odd n goes up by 1: 11, 12, 6, 3, 4, 2, 1.",
        "step": "step goes up by 1 in each call, whichever of the two calls is made."
      },
      "viz": [
        {
          "type": "stackFrames"
        },
        {
          "type": "callTree"
        }
      ]
    }
  ],
  "fix": {
    "story": "sumDown(n) should give back n + (n - 2) + (n - 4) + ... while the numbers are above 0: 9 for 5. For an odd n it crashes.",
    "mode": "functions",
    "code": [
      "static int sumDown(int n) {",
      "    if (n == 0) {",
      "        return 0;",
      "    }",
      "    return n + sumDown(n - 2);",
      "}"
    ],
    "fixed": [
      "static int sumDown(int n) {",
      "    if (n <= 0) {",
      "        return 0;",
      "    }",
      "    return n + sumDown(n - 2);",
      "}"
    ],
    "tests": [
      {
        "id": "f1",
        "driver": [
          "System.out.println(sumDown(5));"
        ],
        "show": "sumDown(5)"
      },
      {
        "id": "f2",
        "driver": [
          "System.out.println(sumDown(6));"
        ],
        "show": "sumDown(6)",
        "edge": "an even n"
      },
      {
        "id": "f3",
        "driver": [
          "System.out.println(sumDown(1));"
        ],
        "show": "sumDown(1)",
        "edge": "n is 1"
      }
    ],
    "bugWhy": "From an odd n, n - 2 goes from 1 to -1 and never hits 0. n <= 0 stops at 0 and at every number below it.",
    "viz": [
      {
        "type": "stackFrames"
      }
    ]
  },
  "write": {
    "mode": "functions",
    "prompt": [
      "Write a method named stepsToZero. It is given n",
      "(0 or more) and gives back how many steps take",
      "n to 0: halve n if it is even, else take away 1.",
      "It calls itself."
    ],
    "tests": [
      {
        "id": "t1",
        "show": "stepsToZero(14)",
        "driver": [
          "System.out.println(stepsToZero(14));"
        ],
        "example": true
      },
      {
        "id": "t2",
        "show": "stepsToZero(0)",
        "driver": [
          "System.out.println(stepsToZero(0));"
        ],
        "edge": "already 0"
      },
      {
        "id": "t3",
        "show": "stepsToZero(1)",
        "driver": [
          "System.out.println(stepsToZero(1));"
        ],
        "edge": "one step"
      },
      {
        "id": "t4",
        "show": "stepsToZero(8)",
        "driver": [
          "System.out.println(stepsToZero(8));"
        ]
      },
      {
        "id": "t5",
        "show": "stepsToZero(15)",
        "driver": [
          "System.out.println(stepsToZero(15));"
        ]
      },
      {
        "id": "t6",
        "show": "stepsToZero(100)",
        "driver": [
          "int s = stepsToZero(100);",
          "System.out.println(s);"
        ]
      }
    ],
    "solution": [
      "static int stepsToZero(int n) {",
      "    if (n == 0) {",
      "        return 0;",
      "    }",
      "    if (n % 2 == 0) {",
      "        return 1 + stepsToZero(n / 2);",
      "    }",
      "    return 1 + stepsToZero(n - 1);",
      "}"
    ],
    "mutants": [
      {
        "id": "base-one",
        "line": 3,
        "find": "return 0;",
        "replace": "return 1;",
        "why": "Every answer is 1 too many. At 0 no steps are left, so the base case gives back 0."
      },
      {
        "id": "halve-always",
        "line": 8,
        "find": "n - 1",
        "replace": "n / 2",
        "why": "Odd numbers were halved too: 15 went to 7. An odd number takes away 1."
      },
      {
        "id": "swapped",
        "line": 5,
        "find": "n % 2 == 0",
        "replace": "n % 2 == 1",
        "why": "The two cases are swapped: odd numbers were halved. Halve n when it is even; take away 1 when it is odd."
      },
      {
        "id": "halving-not-counted",
        "line": 6,
        "find": "return 1 + stepsToZero",
        "replace": "return stepsToZero",
        "why": "The halvings were not counted. Every step, halving or taking away 1, adds 1."
      }
    ],
    "hints": [
      "Base case: n is 0, so no steps are left. Otherwise count 1 step and add what stepsToZero gives back for n halved, or for n - 1 when n is odd.",
      "n is 14, even: halve to 7. 7 is odd: take away 1, 6. Halve to 3, take away 1 to 2, halve to 1, take away 1 to 0. That is 6 steps, so give back 6."
    ],
    "viz": [
      {
        "type": "stackFrames"
      },
      {
        "type": "callTree"
      }
    ]
  }
}
`,feedback:d,headline:`The program crashed on line 6.`,step:399},{name:`TypeScript Day 14`,language:`typescript`,lesson:`{
  "schema": 1,
  "id": "typescript-s01-l14",
  "language": "typescript",
  "stage": 1,
  "day": 14,
  "title": "async and await",
  "goal": "Write async functions that await promises in turn, and know what the caller sees.",
  "minutes": 30,
  "warmup": {
    "lesson": "typescript-s01-l13",
    "item": "p2"
  },
  "watch": [
    {
      "id": "w1",
      "title": "await pauses only its own function",
      "program": {
        "frame": "body",
        "code": [
          "function wait(ms: number): Promise<void> {",
          "  return new Promise<void>((resolve) => setTimeout(resolve, ms));",
          "}",
          "async function load(): Promise<void> {",
          "  console.log(\\"start\\");",
          "  await wait(10);",
          "  console.log(\\"end\\");",
          "}",
          "load();",
          "console.log(\\"after the call\\");"
        ]
      },
      "viz": [
        {
          "type": "eventLoop"
        },
        {
          "type": "stackFrames"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 6,
            "hit": 1
          },
          "text": "await pauses load until the promise from wait is fulfilled. The caller goes on."
        },
        {
          "at": {
            "line": 10,
            "event": "Print",
            "hit": 1
          },
          "text": "The script did not wait for load: after the call prints while load is paused."
        },
        {
          "at": {
            "line": 7,
            "event": "Print",
            "hit": 1
          },
          "text": "After 10 ms the promise is fulfilled, and load goes on from where it paused."
        }
      ]
    },
    {
      "id": "w2",
      "title": "await gives the value; async gives a promise",
      "program": {
        "frame": "body",
        "code": [
          "function priceOf(item: string): Promise<number> {",
          "  return new Promise<number>((resolve) => {",
          "    setTimeout(() => resolve(item.length * 2), 10);",
          "  });",
          "}",
          "async function total(): Promise<number> {",
          "  const a = await priceOf(\\"tea\\");",
          "  const b = await priceOf(\\"cake\\");",
          "  return a + b;",
          "}",
          "const p = total();",
          "console.log(p);",
          "p.then((t) => console.log(\\"total \\" + t));"
        ]
      },
      "viz": [
        {
          "type": "eventLoop"
        },
        {
          "type": "stackFrames"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 12,
            "event": "Print",
            "hit": 1
          },
          "text": "An async function always gives back a promise. total is paused, so p is still pending."
        },
        {
          "at": {
            "line": 7,
            "event": "Declare",
            "hit": 1
          },
          "text": "await gives the value the promise was fulfilled with: a is 6. No then is needed."
        },
        {
          "at": {
            "line": 9,
            "event": "Return",
            "hit": 1
          },
          "text": "return a + b fulfils p with 14. That is what then gets."
        }
      ]
    },
    {
      "id": "w3",
      "title": "Two async functions take turns",
      "program": {
        "frame": "body",
        "code": [
          "function wait(ms: number): Promise<void> {",
          "  return new Promise<void>((resolve) => setTimeout(resolve, ms));",
          "}",
          "async function worker(name: string, ms: number): Promise<void> {",
          "  for (let i = 1; i <= 2; i++) {",
          "    await wait(ms);",
          "    console.log(name + \\" \\" + i);",
          "  }",
          "}",
          "worker(\\"a\\", 10);",
          "worker(\\"b\\", 15);"
        ]
      },
      "viz": [
        {
          "type": "eventLoop"
        },
        {
          "type": "stackFrames"
        }
      ],
      "notes": [
        {
          "at": {
            "line": 4,
            "event": "Call",
            "hit": 2
          },
          "text": "worker b starts while a is paused at its await. Now both are waiting."
        },
        {
          "at": {
            "line": 7,
            "event": "Print",
            "hit": 2
          },
          "text": "b 1 at 15 ms comes between a's lines, at 10 and 20 ms. Each await lets other code go first."
        }
      ]
    }
  ],
  "takeaways": [
    "await p pauses the async function until p settles, then gives its value. The caller goes on meanwhile.",
    "An async function always gives back a promise, fulfilled with what it returns.",
    "Inside one function, awaits run one after another. While it is paused, other code runs."
  ],
  "predict": [
    {
      "id": "p1",
      "prompt": "In which order are the numbers printed?",
      "program": {
        "frame": "body",
        "code": [
          "async function f(): Promise<void> {",
          "  console.log(\\"1\\");",
          "  await Promise.resolve();",
          "  console.log(\\"3\\");",
          "}",
          "f();",
          "console.log(\\"2\\");"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "choice",
      "wrong": [
        {
          "answer": "1\\n3\\n2",
          "why": "await pauses f even for a promise that is already fulfilled, and the caller goes on first.",
          "replay": {
            "line": 7,
            "event": "Print",
            "hit": 1
          }
        },
        {
          "answer": "2\\n1\\n3",
          "why": "Calling f runs it at once, up to its first await.",
          "replay": {
            "line": 2,
            "event": "Print",
            "hit": 1
          }
        }
      ],
      "viz": [
        {
          "type": "eventLoop"
        },
        {
          "type": "stackFrames"
        }
      ],
      "review": "w1",
      "warmupOk": true
    },
    {
      "id": "p2",
      "prompt": "What does this print?",
      "program": {
        "frame": "body",
        "code": [
          "async function double(n: number): Promise<number> {",
          "  return n * 2;",
          "}",
          "async function main(): Promise<void> {",
          "  const a = await double(5);",
          "  const b = double(5);",
          "  console.log(a, b);",
          "}",
          "main();"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "choice",
      "wrong": [
        {
          "answer": "10 10",
          "why": "Without await, b is the promise that double gives back, not its value.",
          "replay": {
            "line": 7,
            "event": "Print",
            "hit": 1
          }
        },
        {
          "answer": "Promise { 10 } Promise { 10 }",
          "why": "With await, a is the value itself: 10.",
          "replay": {
            "line": 5,
            "event": "Declare",
            "hit": 1
          }
        }
      ],
      "viz": [
        {
          "type": "eventLoop"
        },
        {
          "type": "stackFrames"
        }
      ],
      "review": "w2",
      "warmupOk": true
    },
    {
      "id": "p3",
      "prompt": "In which order are the words printed?",
      "program": {
        "frame": "body",
        "code": [
          "function wait(ms: number): Promise<void> {",
          "  return new Promise<void>((resolve) => setTimeout(resolve, ms));",
          "}",
          "async function say(word: string, ms: number): Promise<void> {",
          "  await wait(ms);",
          "  console.log(word);",
          "}",
          "say(\\"late\\", 20);",
          "say(\\"soon\\", 10);",
          "console.log(\\"now\\");"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "grid",
      "wrong": [
        {
          "answer": "late\\nsoon\\nnow",
          "why": "say pauses itself at await, not its caller. The script prints now first.",
          "replay": {
            "line": 10,
            "event": "Print",
            "hit": 1
          }
        },
        {
          "answer": "now\\nlate\\nsoon",
          "why": "Both are waiting at the same time, so the shorter wait ends first.",
          "replay": {
            "line": 6,
            "event": "Print",
            "hit": 1
          }
        }
      ],
      "viz": [
        {
          "type": "eventLoop"
        },
        {
          "type": "stackFrames"
        }
      ],
      "review": "w3",
      "warmupOk": false
    },
    {
      "id": "p4",
      "prompt": "In which order are the lines printed?",
      "program": {
        "frame": "body",
        "code": [
          "function wait(ms: number): Promise<void> {",
          "  return new Promise<void>((resolve) => setTimeout(resolve, ms));",
          "}",
          "async function run(): Promise<void> {",
          "  for (const ms of [30, 10]) {",
          "    await wait(ms);",
          "    console.log(\\"waited \\" + ms);",
          "  }",
          "  console.log(\\"end\\");",
          "}",
          "run();"
        ]
      },
      "ask": {
        "kind": "output"
      },
      "input": "choice",
      "wrong": [
        {
          "answer": "waited 10\\nwaited 30\\nend",
          "why": "In one function, the 30 ms wait ends before the 10 ms wait even starts.",
          "replay": {
            "line": 7,
            "event": "Print",
            "hit": 1
          }
        },
        {
          "answer": "end\\nwaited 30\\nwaited 10",
          "why": "The loop awaits each wait, so end comes only after the loop.",
          "replay": {
            "line": 9,
            "event": "Print",
            "hit": 1
          }
        }
      ],
      "viz": [
        {
          "type": "eventLoop"
        },
        {
          "type": "stackFrames"
        }
      ],
      "review": "w1",
      "warmupOk": false
    }
  ],
  "trace": [
    {
      "id": "t1",
      "prompt": "One row each time line 8 runs. Write the values right after it runs.",
      "program": {
        "frame": "body",
        "code": [
          "function wait(ms: number): Promise<void> {",
          "  return new Promise<void>((resolve) => setTimeout(resolve, ms));",
          "}",
          "async function walk(steps: number[]): Promise<number> {",
          "  let total = 0;",
          "  for (const ms of steps) {",
          "    await wait(ms);",
          "    total = total + ms;",
          "  }",
          "  return total;",
          "}",
          "walk([20, 5, 10]).then((t) => console.log(\\"took \\" + t));"
        ]
      },
      "rows": {
        "line": 8
      },
      "columns": [
        {
          "var": "ms"
        },
        {
          "var": "total"
        }
      ],
      "given": [
        [
          0,
          0
        ]
      ],
      "columnWhy": {
        "ms": "The loop waits at each await before it goes on, so the steps come one after another, in order.",
        "total": "After each wait the time so far grows: 20, then 25, then 35."
      },
      "viz": [
        {
          "type": "eventLoop"
        },
        {
          "type": "stackFrames"
        }
      ]
    }
  ],
  "fix": {
    "story": "fillForm should print open, wait 10 ms, print fill, then print submit.",
    "mode": "functions",
    "code": [
      "function wait(ms: number): Promise<void> {",
      "  return new Promise<void>((resolve) => setTimeout(resolve, ms));",
      "}",
      "",
      "async function fillForm(): Promise<void> {",
      "  console.log(\\"open\\");",
      "  setTimeout(() => console.log(\\"fill\\"), 10);",
      "  console.log(\\"submit\\");",
      "}"
    ],
    "fixed": [
      "function wait(ms: number): Promise<void> {",
      "  return new Promise<void>((resolve) => setTimeout(resolve, ms));",
      "}",
      "",
      "async function fillForm(): Promise<void> {",
      "  console.log(\\"open\\");",
      "  await wait(10);",
      "  console.log(\\"fill\\");",
      "  console.log(\\"submit\\");",
      "}"
    ],
    "tests": [
      {
        "id": "f1",
        "driver": [
          "fillForm();"
        ],
        "show": "fillForm()"
      },
      {
        "id": "f2",
        "driver": [
          "fillForm().then(() => console.log(\\"done\\"));"
        ],
        "show": "fillForm(), then done"
      },
      {
        "id": "f3",
        "driver": [
          "fillForm();",
          "console.log(\\"started\\");"
        ],
        "show": "fillForm(), then started",
        "edge": "the caller goes on"
      }
    ],
    "bugWhy": "setTimeout only queued the print, and the function went on to submit at once. await wait(10) pauses the function itself.",
    "viz": [
      {
        "type": "eventLoop"
      },
      {
        "type": "stackFrames"
      }
    ]
  },
  "write": {
    "mode": "functions",
    "prompt": [
      "Write a wait function as in the lesson, and an",
      "async function named typeSlowly. It is given a",
      "word and ms. It prints each letter after waiting",
      "ms, then gives back the word's length."
    ],
    "tests": [
      {
        "id": "t1",
        "driver": [
          "typeSlowly(\\"hi\\", 10).then((n) => console.log(\\"typed \\" + n));",
          "console.log(\\"typing\\");"
        ],
        "show": "typeSlowly(\\"hi\\", 10)",
        "example": true
      },
      {
        "id": "t2",
        "driver": [
          "typeSlowly(\\"\\", 10).then((n) => console.log(\\"typed \\" + n));",
          "console.log(\\"typing\\");"
        ],
        "show": "typeSlowly(\\"\\", 10)",
        "edge": "an empty word"
      },
      {
        "id": "t3",
        "driver": [
          "typeSlowly(\\"ab\\", 10);",
          "typeSlowly(\\"cd\\", 15);"
        ],
        "show": "typeSlowly(\\"ab\\", 10), typeSlowly(\\"cd\\", 15)",
        "edge": "two at once"
      },
      {
        "id": "t4",
        "driver": [
          "typeSlowly(\\"abc\\", 0).then((n) => console.log(\\"typed \\" + n));",
          "console.log(\\"typing\\");"
        ],
        "show": "typeSlowly(\\"abc\\", 0)",
        "edge": "ms of 0"
      },
      {
        "id": "t5",
        "driver": [
          "async function run(): Promise<void> {",
          "  const n = await typeSlowly(\\"ok\\", 5);",
          "  console.log(\\"then \\" + n);",
          "}",
          "run();"
        ],
        "show": "await typeSlowly(\\"ok\\", 5)"
      },
      {
        "id": "t6",
        "driver": [
          "typeSlowly(\\"xy\\", 20);",
          "typeSlowly(\\"z\\", 30);"
        ],
        "show": "typeSlowly(\\"xy\\", 20), typeSlowly(\\"z\\", 30)"
      }
    ],
    "solution": [
      "function wait(ms: number): Promise<void> {",
      "  return new Promise<void>((resolve) => setTimeout(resolve, ms));",
      "}",
      "",
      "async function typeSlowly(word: string, ms: number): Promise<number> {",
      "  for (const letter of word) {",
      "    await wait(ms);",
      "    console.log(letter);",
      "  }",
      "  return word.length;",
      "}"
    ],
    "mutants": [
      {
        "id": "waits-after",
        "line": 7,
        "find": "await wait(ms);",
        "replace": "console.log(letter);",
        "also": {
          "line": 8,
          "find": "console.log(letter);",
          "replace": "await wait(ms);"
        },
        "why": "The first letter came before typing: it printed before any wait. Wait first, then print."
      },
      {
        "id": "not-awaited",
        "line": 7,
        "find": "await wait(ms);",
        "replace": "wait(ms);",
        "why": "Without await, wait(ms) only made a promise and the loop went on at once. await it."
      },
      {
        "id": "timer-print",
        "line": 7,
        "find": "await wait(ms);",
        "replace": "setTimeout(() => console.log(letter), ms);",
        "also": {
          "line": 8,
          "find": "console.log(letter);",
          "replace": ""
        },
        "why": "The letters went to timers, so the function finished before any was printed. await a wait instead."
      }
    ],
    "hints": [
      "wait(ms) gives back a promise that a timer fulfils after ms. In typeSlowly, loop over the letters: await wait(ms), then print the letter. After the loop, give back the length.",
      "Word hi, ms 10: the function pauses 10 ms and prints h, pauses 10 ms more and prints i, then gives back 2. The caller printed typing while the function was paused, so typing comes first."
    ],
    "viz": [
      {
        "type": "eventLoop"
      },
      {
        "type": "stackFrames"
      }
    ]
  }
}
`,feedback:`{
  "schema": 1,
  "language": "typescript",
  "rules": [
    { "id": "crash-arithmetic", "text": "A division by zero stopped the program. Look at the value of the divisor at this step." },
    { "id": "crash-index", "text": "Index {index} does not exist. The last valid index is {last}." },
    { "id": "crash-null", "text": "{name} is null or undefined here, so there is nothing to read from it." },
    { "id": "crash-stack", "text": "{function} kept calling itself and never reached a case that stops." },
    { "id": "crash-other", "text": "The program stopped with {exception}. Step back to see what led to it." },
    { "id": "infinite-loop", "text": "{condition} never becomes false. Nothing in the loop changes it." },
    { "id": "nothing-printed", "text": "Your code printed nothing. Check that a console.log runs." },
    { "id": "output-stops-early", "text": "The start is right, but your output stops too soon. A loop ends early or a console.log is missing." },
    { "id": "output-too-long", "text": "Everything expected is there, but your code prints more after it.", "loopText": "Everything expected is there, but your code prints more after it. A loop runs too long." },
    { "id": "extra-line-breaks", "text": "The characters are right, but there are too many lines. Each console.log makes one line." },
    { "id": "missing-line-breaks", "text": "The characters are right, but lines are missing. Each console.log makes one line." },
    { "id": "spacing-only", "text": "Only the spaces differ. Compare the spaces in your output with the expected output." },
    { "id": "case-only", "text": "Only capital and small letters differ. Check the spelling of your text." },
    { "id": "integer-division", "text": "A fraction was cut off. Check where the number is rounded." },
    { "id": "prints-instead-of-returns", "text": "{call} needs a value back. Your function logs instead of returning." },
    { "id": "no-such-function", "text": "{call} was not found. Check the name of your function." },
    { "id": "wrong-parameters", "text": "{call} does not fit the parameters of your function. Check how many there are and their types." },
    { "id": "not-static", "text": "{call} cannot reach your function. Check how and where it is declared." },
    { "id": "wrong-return-type", "text": "{call} gives back a different kind of value than the test needs. Check what your function returns." },
    { "id": "input-variable-missing", "text": "Your code must declare a variable named {name} and give it a starting value." },
    { "id": "no-such-method", "text": "{call} needs a method that your class does not have. Check the name of the method and which class it is in." },
    { "id": "no-such-field", "text": "{call} needs a property that your class does not have. Check the name of the property and which class it is in." },
    { "id": "no-such-class", "text": "{call} needs a class that was not found. Check the name of your class." },
    { "id": "wrong-constructor", "text": "{call} makes an object with values that no constructor of yours takes. Check how many there are and their types." },
    { "id": "private-member", "text": "{call} uses something that is private. The test is outside your class, so it cannot reach it." },
    { "id": "not-a-kind-of", "text": "{call} needs one of your classes to be a kind of another. Check extends and implements." }
  ]
}
`,headline:`Line 2, position 1: expected "f", but your code printed "s".`,step:4}];function p(e){let t=/iPhone/.test(e)?`iPhone`:/iPad/.test(e)?`iPad`:/Android/.test(e)?`Android`:`computer`;for(let[n,r]of[[/CriOS\/(\d+)/,`Chrome`],[/FxiOS\/(\d+)/,`Firefox`],[/EdgiOS\/(\d+)|EdgA?\/(\d+)/,`Edge`],[/OPT?\/(\d+)|OPR\/(\d+)/,`Opera`],[/SamsungBrowser\/(\d+)/,`Samsung Internet`],[/Firefox\/(\d+)/,`Firefox`],[/HeadlessChrome\/(\d+)|Chrome\/(\d+)/,`Chrome`],[/Version\/(\d+).*Safari/,`Safari`]]){let i=n.exec(e);if(i)return`${r} ${i.slice(1).find(Boolean)} (${t})`}return`Unknown browser (${t})`}var m=[],h=[];{let e=`lc,34,7n,7,7b,19,,,,2,,2,,,20,b,1c,l,g,,2t,7,2,6,2,2,,4,z,,u,r,2j,b,1m,9,9,,o,4,,9,,3,,5,17,3,1n,9,16,o,,x,1i,3,,i,,7,a,2,t,3,1k,,,7,2,2,2,3,9,,a,2,q,,2,3,1k,,,5,4,2,2,3,3,,u,2,3,,b,3,1k,,,8,,3,,3,k,2,m,6,,3,1k,,,7,2,2,2,3,7,3,a,2,u,,1n,5,3,3,,4,9,,14,5,1j,,,7,,3,,4,7,2,b,2,t,3,1k,,,7,,3,,4,7,2,b,2,f,,c,4,1j,2,,7,,3,,4,9,,a,2,t,3,1y,,4,6,,,,8,i,2,1p,,,8,c,8,2q,,,a,b,7,21,2,r,,,,,,4,2,1d,k,,2,5,b,,10,9,,2u,b,,6,n,4,4,3,g,4,d,,,3,6,,f,,jj,3,qa,4,s,3,t,2,u,2,1s,w,9,,19,3,,,39,2,y,,3a,c,4,c,63,5,1l,a,,,,,2,o,2,,1c,1a,2,c,k,5,1b,h,12,9,c,3,u,d,1k,e,1c,k,48,3,,l,4,,6,,2,3,5i,1s,ek,,5f,x,2da,3,3x,,2o,w,fe,6,2x,2,n9w,4,,a,w,2,28,2,7k,,3,,4,,n,5,4,,2b,2,1e,i,q,i,d,,12,8,p,d,18,4,1b,e,10,,1v,e,c,,8,2,1a,,1f,,,3,2,2,5,2,,,15,5,5,2,6k,8,,2,fn4,,kh,g,g,g,a6,2,gt,,6a,,45,5,1ae,3,,2,5,4,14,3,4,,4l,2,fx,4,1t,5,8t,2,25,6,1y,b,1d,4,3e,3,1h,f,15,,2,2,a,4,19,b,7,,1p,3,10,e,g,2,18,,c,3,1c,e,8,4,,2,2k,c,6,,2,,4d,c,l,4,1j,2,,7,2,2,2,3,9,,a,2,2,7,3,5,1v,9,,,2,,,4,,5,,,e,2,2a,i,n,,29,k,6j,7,2,9,r,2,2a,h,2y,d,2t,3,2,a,74,f,6t,6,,2,2,4,,,,2,3x,7,2,7,3,,s,a,14,7,,4,8,,9,b,1a,g,5i,8,5j,8,,8,2a,m,,e,3e,6,3,,,2,,7,,,1u,5,,2,,5,9n,4,9,2,,,1c,7,3,5,n,,44l,,6,f,8ug,i,1xc,5,1n,7,t4,,,1j,7,4,29,,b,2,f57,2,3mp,1a,2,n,f2,5,3,6,8,8,2,7,u,4,44,3,1iz,1j,4,1e,8,,e,,m,5,,f,11s,7,,h,2,7,,2,,5,2s,,4g,7,af,,1p,4,e4,4,72,2,6r,,2,,7,2,5,,d6,7,31,7,240,5`.split(`,`).map(e=>e?parseInt(e,36):1);for(let t=0,n=0;t<e.length;t++)(t%2?h:m).push(n+=e[t])}function g(e){if(e<768)return!1;for(let t=0,n=m.length;;){let r=t+n>>1;if(e<m[r])n=r;else if(e>=h[r])t=r+1;else return!0;if(t==n)return!1}}function _(e){return e>=127462&&e<=127487}var v=8205;function y(e,t,n=!0,r=!0){return(n?b:x)(e,t,r)}function b(e,t,n){if(t==e.length)return t;t&&C(e.charCodeAt(t))&&ee(e.charCodeAt(t-1))&&t--;let r=S(e,t);for(t+=te(r);t<e.length;){let i=S(e,t);if(r==v||i==v||n&&g(i))t+=te(i),r=i;else if(_(i)){let n=0,r=t-2;for(;r>=0&&_(S(e,r));)n++,r-=2;if(n%2==0)break;t+=2}else break}return t}function x(e,t,n){for(;t>1;){let r=b(e,t-2,n);if(r<t)return r;t--}return 0}function S(e,t){let n=e.charCodeAt(t);if(!ee(n)||t+1==e.length)return n;let r=e.charCodeAt(t+1);return C(r)?(n-55296<<10)+(r-56320)+65536:n}function C(e){return e>=56320&&e<57344}function ee(e){return e>=55296&&e<56320}function te(e){return e<65536?1:2}var w=class e{lineAt(e){if(e<0||e>this.length)throw RangeError(`Invalid position ${e} in document of length ${this.length}`);return this.lineInner(e,!1,1,0)}line(e){if(e<1||e>this.lines)throw RangeError(`Invalid line number ${e} in ${this.lines}-line document`);return this.lineInner(e,!0,1,0)}replace(e,t,n){[e,t]=ue(this,e,t);let r=[];return this.decompose(0,e,r,2),n.length&&n.decompose(0,n.length,r,3),this.decompose(t,this.length,r,1),ne.from(r,this.length-(t-e)+n.length)}append(e){return this.replace(this.length,this.length,e)}slice(e,t=this.length){[e,t]=ue(this,e,t);let n=[];return this.decompose(e,t,n,0),ne.from(n,t-e)}eq(e){if(e==this)return!0;if(e.length!=this.length||e.lines!=this.lines)return!1;let t=this.scanIdentical(e,1),n=this.length-this.scanIdentical(e,-1),r=new oe(this),i=new oe(e);for(let e=t,a=t;;){if(r.next(e),i.next(e),e=0,r.lineBreak!=i.lineBreak||r.done!=i.done||r.value!=i.value)return!1;if(a+=r.value.length,r.done||a>=n)return!0}}iter(e=1){return new oe(this,e)}iterRange(e,t=this.length){return new se(this,e,t)}iterLines(e,t){let n;if(e==null)n=this.iter();else{t??=this.lines+1;let r=this.line(e).from;n=this.iterRange(r,Math.max(r,t==this.lines+1?this.length:t<=1?0:this.line(t-1).to))}return new ce(n)}toString(){return this.sliceString(0)}toJSON(){let e=[];return this.flatten(e),e}constructor(){}static of(t){if(t.length==0)throw RangeError(`A document must have at least one line`);return t.length==1&&!t[0]?e.empty:t.length<=32?new T(t):ne.from(T.split(t,[]))}},T=class e extends w{constructor(e,t=re(e)){super(),this.text=e,this.length=t}get lines(){return this.text.length}get children(){return null}lineInner(e,t,n,r){for(let i=0;;i++){let a=this.text[i],o=r+a.length;if((t?n:o)>=e)return new le(r,o,n,a);r=o+1,n++}}decompose(t,n,r,i){let a=t<=0&&n>=this.length?this:new e(ae(this.text,t,n),Math.min(n,this.length)-Math.max(0,t));if(i&1){let t=r.pop(),n=ie(a.text,t.text.slice(),0,a.length);if(n.length<=32)r.push(new e(n,t.length+a.length));else{let t=n.length>>1;r.push(new e(n.slice(0,t)),new e(n.slice(t)))}}else r.push(a)}replace(t,n,r){if(!(r instanceof e))return super.replace(t,n,r);[t,n]=ue(this,t,n);let i=ie(this.text,ie(r.text,ae(this.text,0,t)),n),a=this.length+r.length-(n-t);return i.length<=32?new e(i,a):ne.from(e.split(i,[]),a)}sliceString(e,t=this.length,n=`
`){[e,t]=ue(this,e,t);let r=``;for(let i=0,a=0;i<=t&&a<this.text.length;a++){let o=this.text[a],s=i+o.length;i>e&&a&&(r+=n),e<s&&t>i&&(r+=o.slice(Math.max(0,e-i),t-i)),i=s+1}return r}flatten(e){for(let t of this.text)e.push(t)}scanIdentical(){return 0}static split(t,n){let r=[],i=-1;for(let a of t)r.push(a),i+=a.length+1,r.length==32&&(n.push(new e(r,i)),r=[],i=-1);return i>-1&&n.push(new e(r,i)),n}},ne=class e extends w{constructor(e,t){super(),this.children=e,this.length=t,this.lines=0;for(let t of e)this.lines+=t.lines}lineInner(e,t,n,r){for(let i=0;;i++){let a=this.children[i],o=r+a.length,s=n+a.lines-1;if((t?s:o)>=e)return a.lineInner(e,t,n,r);r=o+1,n=s+1}}decompose(e,t,n,r){for(let i=0,a=0;a<=t&&i<this.children.length;i++){let o=this.children[i],s=a+o.length;if(e<=s&&t>=a){let i=r&(a<=e|(s>=t?2:0));a>=e&&s<=t&&!i?n.push(o):o.decompose(e-a,t-a,n,i)}a=s+1}}replace(t,n,r){if([t,n]=ue(this,t,n),r.lines<this.lines)for(let i=0,a=0;i<this.children.length;i++){let o=this.children[i],s=a+o.length;if(t>=a&&n<=s){let c=o.replace(t-a,n-a,r),l=this.lines-o.lines+c.lines;if(c.lines<l>>4&&c.lines>l>>6){let a=this.children.slice();return a[i]=c,new e(a,this.length-(n-t)+r.length)}return super.replace(a,s,c)}a=s+1}return super.replace(t,n,r)}sliceString(e,t=this.length,n=`
`){[e,t]=ue(this,e,t);let r=``;for(let i=0,a=0;i<this.children.length&&a<=t;i++){let o=this.children[i],s=a+o.length;a>e&&i&&(r+=n),e<s&&t>a&&(r+=o.sliceString(e-a,t-a,n)),a=s+1}return r}flatten(e){for(let t of this.children)t.flatten(e)}scanIdentical(t,n){if(!(t instanceof e))return 0;let r=0,[i,a,o,s]=n>0?[0,0,this.children.length,t.children.length]:[this.children.length-1,t.children.length-1,-1,-1];for(;;i+=n,a+=n){if(i==o||a==s)return r;let e=this.children[i],c=t.children[a];if(e!=c)return r+e.scanIdentical(c,n);r+=e.length+1}}static from(t,n=t.reduce((e,t)=>e+t.length+1,-1)){let r=0;for(let e of t)r+=e.lines;if(r<32){let e=[];for(let n of t)n.flatten(e);return new T(e,n)}let i=Math.max(32,r>>5),a=i<<1,o=i>>1,s=[],c=0,l=-1,u=[];function d(t){let n;if(t.lines>a&&t instanceof e)for(let e of t.children)d(e);else t.lines>o&&(c>o||!c)?(f(),s.push(t)):t instanceof T&&c&&(n=u[u.length-1])instanceof T&&t.lines+n.lines<=32?(c+=t.lines,l+=t.length+1,u[u.length-1]=new T(n.text.concat(t.text),n.length+1+t.length)):(c+t.lines>i&&f(),c+=t.lines,l+=t.length+1,u.push(t))}function f(){c!=0&&(s.push(u.length==1?u[0]:e.from(u,l)),l=-1,c=u.length=0)}for(let e of t)d(e);return f(),s.length==1?s[0]:new e(s,n)}};w.empty=new T([``],0);function re(e){let t=-1;for(let n of e)t+=n.length+1;return t}function ie(e,t,n=0,r=1e9){for(let i=0,a=0,o=!0;a<e.length&&i<=r;a++){let s=e[a],c=i+s.length;c>=n&&(c>r&&(s=s.slice(0,r-i)),i<n&&(s=s.slice(n-i)),o?(t[t.length-1]+=s,o=!1):t.push(s)),i=c+1}return t}function ae(e,t,n){return ie(e,[``],t,n)}var oe=class{constructor(e,t=1){this.dir=t,this.done=!1,this.lineBreak=!1,this.value=``,this.nodes=[e],this.offsets=[t>0?1:(e instanceof T?e.text.length:e.children.length)<<1]}nextInner(e,t){for(this.done=this.lineBreak=!1;;){let n=this.nodes.length-1,r=this.nodes[n],i=this.offsets[n],a=i>>1,o=r instanceof T?r.text.length:r.children.length;if(a==(t>0?o:0)){if(n==0)return this.done=!0,this.value=``,this;t>0&&this.offsets[n-1]++,this.nodes.pop(),this.offsets.pop()}else if((i&1)==(t>0?0:1)){if(this.offsets[n]+=t,e==0)return this.lineBreak=!0,this.value=`
`,this;e--}else if(r instanceof T){let i=r.text[a+(t<0?-1:0)];if(this.offsets[n]+=t,i.length>Math.max(0,e))return this.value=e==0?i:t>0?i.slice(e):i.slice(0,i.length-e),this;e-=i.length}else{let i=r.children[a+(t<0?-1:0)];e>i.length?(e-=i.length,this.offsets[n]+=t):(t<0&&this.offsets[n]--,this.nodes.push(i),this.offsets.push(t>0?1:(i instanceof T?i.text.length:i.children.length)<<1))}}}next(e=0){return e<0&&(this.nextInner(-e,-this.dir),e=this.value.length),this.nextInner(e,this.dir)}},se=class{constructor(e,t,n){this.value=``,this.done=!1,this.cursor=new oe(e,t>n?-1:1),this.pos=t>n?e.length:0,this.from=Math.min(t,n),this.to=Math.max(t,n)}nextInner(e,t){if(t<0?this.pos<=this.from:this.pos>=this.to)return this.value=``,this.done=!0,this;e+=Math.max(0,t<0?this.pos-this.to:this.from-this.pos);let n=t<0?this.pos-this.from:this.to-this.pos;e>n&&(e=n),n-=e;let{value:r}=this.cursor.next(e);return this.pos+=(r.length+e)*t,this.value=r.length<=n?r:t<0?r.slice(r.length-n):r.slice(0,n),this.done=!this.value,this}next(e=0){return e<0?e=Math.max(e,this.from-this.pos):e>0&&(e=Math.min(e,this.to-this.pos)),this.nextInner(e,this.cursor.dir)}get lineBreak(){return this.cursor.lineBreak&&this.value!=``}},ce=class{constructor(e){this.inner=e,this.afterBreak=!0,this.value=``,this.done=!1}next(e=0){let{done:t,lineBreak:n,value:r}=this.inner.next(e);return t&&this.afterBreak?(this.value=``,this.afterBreak=!1):t?(this.done=!0,this.value=``):n?this.afterBreak?this.value=``:(this.afterBreak=!0,this.next()):(this.value=r,this.afterBreak=!1),this}get lineBreak(){return!1}};typeof Symbol<`u`&&(w.prototype[Symbol.iterator]=function(){return this.iter()},oe.prototype[Symbol.iterator]=se.prototype[Symbol.iterator]=ce.prototype[Symbol.iterator]=function(){return this});var le=class{constructor(e,t,n,r){this.from=e,this.to=t,this.number=n,this.text=r}get length(){return this.to-this.from}};function ue(e,t,n){return t=Math.max(0,Math.min(e.length,t)),[t,Math.max(t,Math.min(e.length,n))]}function E(e,t,n=!0,r=!0){return y(e,t,n,r)}function de(e,t){let n=e.charCodeAt(t);if(!(n>=55296&&n<56320)||t+1==e.length)return n;let r=e.charCodeAt(t+1);return r>=56320&&r<57344?(n-55296<<10)+(r-56320)+65536:n}var fe=/\r\n?|\n/,pe=(function(e){return e[e.Simple=0]=`Simple`,e[e.TrackDel=1]=`TrackDel`,e[e.TrackBefore=2]=`TrackBefore`,e[e.TrackAfter=3]=`TrackAfter`,e})(pe||={}),me=class e{constructor(e){this.sections=e}get length(){let e=0;for(let t=0;t<this.sections.length;t+=2)e+=this.sections[t];return e}get newLength(){let e=0;for(let t=0;t<this.sections.length;t+=2){let n=this.sections[t+1];e+=n<0?this.sections[t]:n}return e}get empty(){return this.sections.length==0||this.sections.length==2&&this.sections[1]<0}iterGaps(e){for(let t=0,n=0,r=0;t<this.sections.length;){let i=this.sections[t++],a=this.sections[t++];a<0?(e(n,r,i),r+=i):r+=a,n+=i}}iterChangedRanges(e,t=!1){_e(this,e,t)}get invertedDesc(){let t=[];for(let e=0;e<this.sections.length;){let n=this.sections[e++],r=this.sections[e++];r<0?t.push(n,r):t.push(r,n)}return new e(t)}composeDesc(e){return this.empty?e:e.empty?this:ye(this,e)}mapDesc(e,t=!1){return e.empty?this:ve(this,e,t)}mapPos(e,t=-1,n=pe.Simple){let r=0,i=0;for(let a=0;a<this.sections.length;){let o=this.sections[a++],s=this.sections[a++],c=r+o;if(s<0){if(c>e)return i+(e-r);i+=o}else{if(n!=pe.Simple&&c>=e&&(n==pe.TrackDel&&r<e&&c>e||n==pe.TrackBefore&&r<e||n==pe.TrackAfter&&c>e))return null;if(c>e||c==e&&t<0&&!o)return e==r||t<0?i:i+s;i+=s}r=c}if(e>r)throw RangeError(`Position ${e} is out of range for changeset of length ${r}`);return i}touchesRange(e,t=e){for(let n=0,r=0;n<this.sections.length&&r<=t;){let i=this.sections[n++],a=this.sections[n++],o=r+i;if(a>=0&&r<=t&&o>=e)return r<e&&o>t?`cover`:!0;r=o}return!1}toString(){let e=``;for(let t=0;t<this.sections.length;){let n=this.sections[t++],r=this.sections[t++];e+=(e?` `:``)+n+(r>=0?`:`+r:``)}return e}toJSON(){return this.sections}static fromJSON(t){if(!Array.isArray(t)||t.length%2||t.some(e=>typeof e!=`number`))throw RangeError(`Invalid JSON representation of ChangeDesc`);return new e(t)}static create(t){return new e(t)}},he=class e extends me{constructor(e,t){super(e),this.inserted=t}apply(e){if(this.length!=e.length)throw RangeError(`Applying change set to a document with the wrong length`);return _e(this,(t,n,r,i,a)=>e=e.replace(r,r+(n-t),a),!1),e}mapDesc(e,t=!1){return ve(this,e,t,!0)}invert(t){let n=this.sections.slice(),r=[];for(let e=0,i=0;e<n.length;e+=2){let a=n[e],o=n[e+1];if(o>=0){n[e]=o,n[e+1]=a;let s=e>>1;for(;r.length<s;)r.push(w.empty);r.push(a?t.slice(i,i+a):w.empty)}i+=a}return new e(n,r)}compose(e){return this.empty?e:e.empty?this:ye(this,e,!0)}map(e,t=!1){return e.empty?this:ve(this,e,t,!0)}iterChanges(e,t=!1){_e(this,e,t)}get desc(){return me.create(this.sections)}filter(t){let n=[],r=[],i=[],a=new be(this);e:for(let e=0,o=0;;){let s=e==t.length?1e9:t[e++];for(;o<s||o==s&&a.len==0;){if(a.done)break e;let e=Math.min(a.len,s-o);D(i,e,-1);let t=a.ins==-1?-1:a.off==0?a.ins:0;D(n,e,t),t>0&&ge(r,n,a.text),a.forward(e),o+=e}let c=t[e++];for(;o<c;){if(a.done)break e;let e=Math.min(a.len,c-o);D(n,e,-1),D(i,e,a.ins==-1?-1:a.off==0?a.ins:0),a.forward(e),o+=e}}return{changes:new e(n,r),filtered:me.create(i)}}toJSON(){let e=[];for(let t=0;t<this.sections.length;t+=2){let n=this.sections[t],r=this.sections[t+1];r<0?e.push(n):r==0?e.push([n]):e.push([n].concat(this.inserted[t>>1].toJSON()))}return e}static of(t,n,r){let i=[],a=[],o=0,s=null;function c(t=!1){if(!t&&!i.length)return;o<n&&D(i,n-o,-1);let r=new e(i,a);s=s?s.compose(r.map(s)):r,i=[],a=[],o=0}function l(t){if(Array.isArray(t))for(let e of t)l(e);else if(t instanceof e){if(t.length!=n)throw RangeError(`Mismatched change set length (got ${t.length}, expected ${n})`);c(),s=s?s.compose(t.map(s)):t}else{let{from:e,to:s=e,insert:l}=t;if(e>s||e<0||s>n)throw RangeError(`Invalid change range ${e} to ${s} (in doc of length ${n})`);let u=l?typeof l==`string`?w.of(l.split(r||fe)):l:w.empty,d=u.length;if(e==s&&d==0)return;e<o&&c(),e>o&&D(i,e-o,-1),D(i,s-e,d),ge(a,i,u),o=s}}return l(t),c(!s),s}static empty(t){return new e(t?[t,-1]:[],[])}static fromJSON(t){if(!Array.isArray(t))throw RangeError(`Invalid JSON representation of ChangeSet`);let n=[],r=[];for(let e=0;e<t.length;e++){let i=t[e];if(typeof i==`number`)n.push(i,-1);else if(!Array.isArray(i)||typeof i[0]!=`number`||i.some((e,t)=>t&&typeof e!=`string`))throw RangeError(`Invalid JSON representation of ChangeSet`);else if(i.length==1)n.push(i[0],0);else{for(;r.length<e;)r.push(w.empty);r[e]=w.of(i.slice(1)),n.push(i[0],r[e].length)}}return new e(n,r)}static createSet(t,n){return new e(t,n)}};function D(e,t,n,r=!1){if(t==0&&n<=0)return;let i=e.length-2;i>=0&&n<=0&&n==e[i+1]?e[i]+=t:i>=0&&t==0&&e[i]==0?e[i+1]+=n:r?(e[i]+=t,e[i+1]+=n):e.push(t,n)}function ge(e,t,n){if(n.length==0)return;let r=t.length-2>>1;if(r<e.length)e[e.length-1]=e[e.length-1].append(n);else{for(;e.length<r;)e.push(w.empty);e.push(n)}}function _e(e,t,n){let r=e.inserted;for(let i=0,a=0,o=0;o<e.sections.length;){let s=e.sections[o++],c=e.sections[o++];if(c<0)i+=s,a+=s;else{let l=i,u=a,d=w.empty;for(;l+=s,u+=c,c&&r&&(d=d.append(r[o-2>>1])),!(n||o==e.sections.length||e.sections[o+1]<0);)s=e.sections[o++],c=e.sections[o++];t(i,l,a,u,d),i=l,a=u}}}function ve(e,t,n,r=!1){let i=[],a=r?[]:null,o=new be(e),s=new be(t);for(let e=-1;;)if(o.done&&s.len||s.done&&o.len)throw Error(`Mismatched change set lengths`);else if(o.ins==-1&&s.ins==-1){let e=Math.min(o.len,s.len);D(i,e,-1),o.forward(e),s.forward(e)}else if(s.ins>=0&&(o.ins<0||e==o.i||o.off==0&&(s.len<o.len||s.len==o.len&&!n))){let t=s.len;for(D(i,s.ins,-1);t;){let n=Math.min(o.len,t);o.ins>=0&&e<o.i&&o.len<=n&&(D(i,0,o.ins),a&&ge(a,i,o.text),e=o.i),o.forward(n),t-=n}s.next()}else if(o.ins>=0){let t=0,n=o.len;for(;n;)if(s.ins==-1){let e=Math.min(n,s.len);t+=e,n-=e,s.forward(e)}else if(s.ins==0&&s.len<n)n-=s.len,s.next();else break;D(i,t,e<o.i?o.ins:0),a&&e<o.i&&ge(a,i,o.text),e=o.i,o.forward(o.len-n)}else if(o.done&&s.done)return a?he.createSet(i,a):me.create(i);else throw Error(`Mismatched change set lengths`)}function ye(e,t,n=!1){let r=[],i=n?[]:null,a=new be(e),o=new be(t);for(let e=!1;;)if(a.done&&o.done)return i?he.createSet(r,i):me.create(r);else if(a.ins==0)D(r,a.len,0,e),a.next();else if(o.len==0&&!o.done)D(r,0,o.ins,e),i&&ge(i,r,o.text),o.next();else if(a.done||o.done)throw Error(`Mismatched change set lengths`);else{let t=Math.min(a.len2,o.len),n=r.length;if(a.ins==-1){let n=o.ins==-1?-1:o.off?0:o.ins;D(r,t,n,e),i&&n&&ge(i,r,o.text)}else o.ins==-1?(D(r,a.off?0:a.len,t,e),i&&ge(i,r,a.textBit(t))):(D(r,a.off?0:a.len,o.off?0:o.ins,e),i&&!o.off&&ge(i,r,o.text));e=(a.ins>t||o.ins>=0&&o.len>t)&&(e||r.length>n),a.forward2(t),o.forward(t)}}var be=class{constructor(e){this.set=e,this.i=0,this.next()}next(){let{sections:e}=this.set;this.i<e.length?(this.len=e[this.i++],this.ins=e[this.i++]):(this.len=0,this.ins=-2),this.off=0}get done(){return this.ins==-2}get len2(){return this.ins<0?this.len:this.ins}get text(){let{inserted:e}=this.set,t=this.i-2>>1;return t>=e.length?w.empty:e[t]}textBit(e){let{inserted:t}=this.set,n=this.i-2>>1;return n>=t.length&&!e?w.empty:t[n].slice(this.off,e==null?void 0:this.off+e)}forward(e){e==this.len?this.next():(this.len-=e,this.off+=e)}forward2(e){this.ins==-1?this.forward(e):e==this.ins?this.next():(this.ins-=e,this.off+=e)}},xe=class e{constructor(e,t,n,r){this.from=e,this.to=t,this.flags=n,this.goalColumn=r}get anchor(){return this.flags&32?this.to:this.from}get head(){return this.flags&32?this.from:this.to}get empty(){return this.from==this.to}get assoc(){return this.flags&8?-1:this.flags&16?1:0}get undirectional(){return(this.flags&64)>0}get bidiLevel(){let e=this.flags&7;return e==7?null:e}map(t,n=-1){let r,i;return this.empty?r=i=t.mapPos(this.from,n):(r=t.mapPos(this.from,1),i=t.mapPos(this.to,-1)),r==this.from&&i==this.to?this:new e(r,i,this.flags,this.goalColumn)}extend(e,t=e,n=0){if(e<=this.anchor&&t>=this.anchor)return O.range(e,t,void 0,void 0,n);let r=Math.abs(e-this.anchor)>Math.abs(t-this.anchor)?e:t;return O.range(this.anchor,r,void 0,void 0,n)}eq(e,t=!1){return this.anchor==e.anchor&&this.head==e.head&&this.goalColumn==e.goalColumn&&(!t||!this.empty||this.assoc==e.assoc)}toJSON(){return{anchor:this.anchor,head:this.head}}static fromJSON(e){if(!e||typeof e.anchor!=`number`||typeof e.head!=`number`)throw RangeError(`Invalid JSON representation for SelectionRange`);return O.range(e.anchor,e.head)}static create(t,n,r,i){return new e(t,n,r,i)}},O=class e{constructor(e,t){this.ranges=e,this.mainIndex=t}map(t,n=-1){return t.empty?this:e.create(this.ranges.map(e=>e.map(t,n)),this.mainIndex)}eq(e,t=!1){if(this.ranges.length!=e.ranges.length||this.mainIndex!=e.mainIndex)return!1;for(let n=0;n<this.ranges.length;n++)if(!this.ranges[n].eq(e.ranges[n],t))return!1;return!0}get main(){return this.ranges[this.mainIndex]}asSingle(){return this.ranges.length==1?this:new e([this.main],0)}addRange(t,n=!0){return e.create([t].concat(this.ranges),n?0:this.mainIndex+1)}replaceRange(t,n=this.mainIndex){let r=this.ranges.slice();return r[n]=t,e.create(r,this.mainIndex)}toJSON(){return{ranges:this.ranges.map(e=>e.toJSON()),main:this.mainIndex}}static fromJSON(t){if(!t||!Array.isArray(t.ranges)||typeof t.main!=`number`||t.main>=t.ranges.length)throw RangeError(`Invalid JSON representation for EditorSelection`);return new e(t.ranges.map(e=>xe.fromJSON(e)),t.main)}static single(t,n=t){return new e([e.range(t,n)],0)}static create(t,n=0){if(t.length==0)throw RangeError(`A selection needs at least one range`);for(let r=0,i=0;i<t.length;i++){let a=t[i];if(a.empty?a.from<=r:a.from<r)return e.normalized(t.slice(),n);r=a.to}return new e(t,n)}static cursor(e,t=0,n,r){return xe.create(e,e,(t==0?0:t<0?8:16)|(n==null?7:Math.min(6,n)),r)}static range(e,t,n,r,i){let a=r==null?7:Math.min(6,r);return!i&&e!=t&&(i=t<e?1:-1),i&&(a|=i<0?8:16),t<e?xe.create(t,e,a|32,n):xe.create(e,t,a,n)}static undirectionalRange(e,t){return xe.create(e,t,64,void 0)}static normalized(t,n=0){let r=t[n];t.sort((e,t)=>e.from-t.from),n=t.indexOf(r);for(let r=1;r<t.length;r++){let i=t[r],a=t[r-1];if(i.empty?i.from<=a.to:i.from<a.to){let o=a.from,s=Math.max(i.to,a.to);r<=n&&n--,t.splice(--r,2,i.anchor>i.head?e.range(s,o):e.range(o,s))}}return new e(t,n)}};function Se(e,t){for(let n of e.ranges)if(n.to>t)throw RangeError(`Selection points outside of document`)}var Ce=0,k=class e{constructor(e,t,n,r,i){this.combine=e,this.compareInput=t,this.compare=n,this.isStatic=r,this.id=Ce++,this.default=e([]),this.extensions=typeof i==`function`?i(this):i}get reader(){return this}static define(t={}){return new e(t.combine||(e=>e),t.compareInput||((e,t)=>e===t),t.compare||(t.combine?(e,t)=>e===t:we),!!t.static,t.enables)}of(e){return new Te([],this,0,e)}compute(e,t){if(this.isStatic)throw Error(`Can't compute a static facet`);return new Te(e,this,1,t)}computeN(e,t){if(this.isStatic)throw Error(`Can't compute a static facet`);return new Te(e,this,2,t)}from(e,t){return t||=e=>e,this.compute([e],n=>t(n.field(e)))}};function we(e,t){return e==t||e.length==t.length&&e.every((e,n)=>e===t[n])}var Te=class{constructor(e,t,n,r){this.dependencies=e,this.facet=t,this.type=n,this.value=r,this.id=Ce++}dynamicSlot(e){let t=this.value,n=this.facet.compareInput,r=this.id,i=e[r]>>1,a=this.type==2,o=!1,s=!1,c=[];for(let t of this.dependencies)t==`doc`?o=!0:t==`selection`?s=!0:(e[t.id]??1)&1||c.push(e[t.id]);return{create(e){return e.values[i]=t(e),1},update(e,r){if(o&&r.docChanged||s&&(r.docChanged||r.selection)||et(e,c)){let r=t(e);if(a?!Ee(r,e.values[i],n):!n(r,e.values[i]))return e.values[i]=r,1}return 0},reconfigure:(e,o)=>{let s,c=o.config.address[r];if(c!=null){let r=pt(o,c);if(this.dependencies.every(t=>t instanceof k?o.facet(t)===e.facet(t):t instanceof rt?o.field(t,!1)==e.field(t,!1):!0)||(a?Ee(s=t(e),r,n):n(s=t(e),r)))return e.values[i]=r,0}else s=t(e);return e.values[i]=s,1}}}get extension(){return this}};function Ee(e,t,n){if(e.length!=t.length)return!1;for(let r=0;r<e.length;r++)if(!n(e[r],t[r]))return!1;return!0}function et(e,t){let n=!1;for(let r of t)ft(e,r)&1&&(n=!0);return n}function tt(e,t,n){let r=n.map(t=>e[t.id]),i=n.map(e=>e.type),a=r.filter(e=>!(e&1)),o=e[t.id]>>1;function s(e){let n=[];for(let t=0;t<r.length;t++){let a=pt(e,r[t]);if(i[t]==2)for(let e of a)n.push(e);else n.push(a)}return t.combine(n)}return{create(e){for(let t of r)ft(e,t);return e.values[o]=s(e),1},update(e,n){if(!et(e,a))return 0;let r=s(e);return t.compare(r,e.values[o])?0:(e.values[o]=r,1)},reconfigure(e,i){let a=et(e,r),c=i.config.facets[t.id],l=i.facet(t);if(c&&!a&&we(n,c))return e.values[o]=l,0;let u=s(e);return t.compare(u,l)?(e.values[o]=l,0):(e.values[o]=u,1)}}}var nt=k.define({static:!0}),rt=class e{constructor(e,t,n,r,i){this.id=e,this.createF=t,this.updateF=n,this.compareF=r,this.spec=i,this.provides=void 0}static define(t){let n=new e(Ce++,t.create,t.update,t.compare||((e,t)=>e===t),t);return t.provide&&(n.provides=t.provide(n)),n}create(e){return(e.facet(nt).find(e=>e.field==this)?.create||this.createF)(e)}slot(e){let t=e[this.id]>>1;return{create:e=>(e.values[t]=this.create(e),1),update:(e,n)=>{let r=e.values[t],i=this.updateF(r,n);return this.compareF(r,i)?0:(e.values[t]=i,1)},reconfigure:(e,n)=>{let r=e.facet(nt),i=n.facet(nt),a;return(a=r.find(e=>e.field==this))&&a!=i.find(e=>e.field==this)?(e.values[t]=a.create(e),1):n.config.address[this.id]==null?(e.values[t]=this.create(e),1):(e.values[t]=n.field(this),0)}}}init(e){return[this,nt.of({field:this,create:e})]}get extension(){return this}},it={lowest:4,low:3,default:2,high:1,highest:0};function at(e){return t=>new st(t,e)}var ot={highest:at(it.highest),high:at(it.high),default:at(it.default),low:at(it.low),lowest:at(it.lowest)},st=class{constructor(e,t){this.inner=e,this.prec=t}get extension(){return this}},ct=class e{of(e){return new lt(this,e)}reconfigure(t){return e.reconfigure.of({compartment:this,extension:t})}get(e){return e.config.compartments.get(this)}},lt=class{constructor(e,t){this.compartment=e,this.inner=t}get extension(){return this}},ut=class e{constructor(e,t,n,r,i,a){for(this.base=e,this.compartments=t,this.dynamicSlots=n,this.address=r,this.staticValues=i,this.facets=a,this.statusTemplate=[];this.statusTemplate.length<n.length;)this.statusTemplate.push(0)}staticFacet(e){let t=this.address[e.id];return t==null?e.default:this.staticValues[t>>1]}static resolve(t,n,r){let i=[],a=Object.create(null),o=new Map;for(let e of dt(t,n,o))e instanceof rt?i.push(e):(a[e.facet.id]||(a[e.facet.id]=[])).push(e);let s=Object.create(null),c=[],l=[];for(let e of i)s[e.id]=l.length<<1,l.push(t=>e.slot(t));let u=r?.config.facets;for(let e in a){let t=a[e],n=t[0].facet,i=u&&u[e]||[];if(t.every(e=>e.type==0)){if(s[n.id]=c.length<<1|1,we(i,t))c.push(r.facet(n));else{let e=n.combine(t.map(e=>e.value));c.push(r&&n.compare(e,r.facet(n))?r.facet(n):e)}}else{for(let e of t)e.type==0?(s[e.id]=c.length<<1|1,c.push(e.value)):(s[e.id]=l.length<<1,l.push(t=>e.dynamicSlot(t)));s[n.id]=l.length<<1,l.push(e=>tt(e,n,t))}}let d=l.map(e=>e(s));return new e(t,o,d,s,c,a)}};function dt(e,t,n){let r=[[],[],[],[],[]],i=new Map;function a(e,o){let s=i.get(e);if(s!=null){if(s<=o)return;let t=r[s].indexOf(e);t>-1&&r[s].splice(t,1),e instanceof lt&&n.delete(e.compartment)}if(i.set(e,o),Array.isArray(e))for(let t of e)a(t,o);else if(e instanceof lt){if(n.has(e.compartment))throw RangeError(`Duplicate use of compartment in extensions`);let r=t.get(e.compartment)||e.inner;n.set(e.compartment,r),a(r,o)}else if(e instanceof st)a(e.inner,e.prec);else if(e instanceof rt)r[o].push(e),e.provides&&a(e.provides,o);else if(e instanceof Te)r[o].push(e),e.facet.extensions&&a(e.facet.extensions,it.default);else{let t=e.extension;if(!t)throw Error(`Unrecognized extension value in extension set (${e}).`);if(t==e)throw Error(`Unrecognized extension value in extension set (${e}). This sometimes happens because multiple instances of @codemirror/state are loaded, breaking instanceof checks.`);a(t,o)}}return a(e,it.default),r.reduce((e,t)=>e.concat(t))}function ft(e,t){if(t&1)return 2;let n=t>>1,r=e.status[n];if(r==4)throw Error(`Cyclic dependency between fields and/or facets`);if(r&2)return r;e.status[n]=4;let i=e.computeSlot(e,e.config.dynamicSlots[n]);return e.status[n]=2|i}function pt(e,t){return t&1?e.config.staticValues[t>>1]:e.values[t>>1]}var mt=k.define(),ht=k.define({combine:e=>e.some(e=>e),static:!0}),gt=k.define({combine:e=>e.length?e[0]:void 0,static:!0}),_t=k.define(),vt=k.define(),yt=k.define(),bt=k.define({combine:e=>e.length?e[0]:!1}),xt=class{constructor(e,t){this.type=e,this.value=t}static define(){return new St}},St=class{of(e){return new xt(this,e)}},Ct=class{constructor(e){this.map=e}of(e){return new A(this,e)}},A=class e{constructor(e,t){this.type=e,this.value=t}map(t){let n=this.type.map(this.value,t);return n===void 0?void 0:n==this.value?this:new e(this.type,n)}is(e){return this.type==e}static define(e={}){return new Ct(e.map||(e=>e))}static mapEffects(e,t){if(!e.length)return e;let n=[];for(let r of e){let e=r.map(t);e&&n.push(e)}return n}};A.reconfigure=A.define(),A.appendConfig=A.define();var j=class e{constructor(t,n,r,i,a,o){this.startState=t,this.changes=n,this.selection=r,this.effects=i,this.annotations=a,this.scrollIntoView=o,this._doc=null,this._state=null,r&&Se(r,n.newLength),a.some(t=>t.type==e.time)||(this.annotations=a.concat(e.time.of(Date.now())))}static create(t,n,r,i,a,o){return new e(t,n,r,i,a,o)}get newDoc(){return this._doc||=this.changes.apply(this.startState.doc)}get newSelection(){return this.selection||this.startState.selection.map(this.changes)}get state(){return this._state||this.startState.applyTransaction(this),this._state}annotation(e){for(let t of this.annotations)if(t.type==e)return t.value}get docChanged(){return!this.changes.empty}get reconfigured(){return this.startState.config!=this.state.config}isUserEvent(t){let n=this.annotation(e.userEvent);return!!(n&&(n==t||n.length>t.length&&n.slice(0,t.length)==t&&n[t.length]==`.`))}};j.time=xt.define(),j.userEvent=xt.define(),j.addToHistory=xt.define(),j.remote=xt.define();function wt(e,t){let n=[];for(let r=0,i=0;;){let a,o;if(r<e.length&&(i==t.length||t[i]>=e[r]))a=e[r++],o=e[r++];else if(i<t.length)a=t[i++],o=t[i++];else return n;!n.length||n[n.length-1]<a?n.push(a,o):n[n.length-1]<o&&(n[n.length-1]=o)}}function Tt(e,t,n){let r,i,a;return n?(r=t.changes,i=he.empty(t.changes.length),a=e.changes.compose(t.changes)):(r=t.changes.map(e.changes),i=e.changes.mapDesc(t.changes,!0),a=e.changes.compose(r)),{changes:a,selection:t.selection?t.selection.map(i):e.selection?.map(r),effects:A.mapEffects(e.effects,r).concat(A.mapEffects(t.effects,i)),annotations:e.annotations.length?e.annotations.concat(t.annotations):t.annotations,scrollIntoView:e.scrollIntoView||t.scrollIntoView}}function Et(e,t,n){let r=t.selection,i=an(t.annotations);return t.userEvent&&(i=i.concat(j.userEvent.of(t.userEvent))),{changes:t.changes instanceof he?t.changes:he.of(t.changes||[],n,e.facet(gt)),selection:r&&(r instanceof O?r:O.single(r.anchor,r.head)),effects:an(t.effects),annotations:i,scrollIntoView:!!t.scrollIntoView}}function en(e,t,n){let r=Et(e,t.length?t[0]:{},e.doc.length);t.length&&t[0].filter===!1&&(n=!1);for(let i=1;i<t.length;i++){t[i].filter===!1&&(n=!1);let a=!!t[i].sequential;r=Tt(r,Et(e,t[i],a?r.changes.newLength:e.doc.length),a)}let i=j.create(e,r.changes,r.selection,r.effects,r.annotations,r.scrollIntoView);return nn(n?tn(i):i)}function tn(e){let t=e.startState,n=!0;for(let r of t.facet(_t)){let t=r(e);if(t===!1){n=!1;break}Array.isArray(t)&&(n=n===!0?t:wt(n,t))}if(n!==!0){let r,i;if(n===!1)i=e.changes.invertedDesc,r=he.empty(t.doc.length);else{let t=e.changes.filter(n);r=t.changes,i=t.filtered.mapDesc(t.changes).invertedDesc}e=j.create(t,r,e.selection&&e.selection.map(i),A.mapEffects(e.effects,i),e.annotations,e.scrollIntoView)}let r=t.facet(vt);for(let n=r.length-1;n>=0;n--){let i=r[n](e);e=i instanceof j?i:Array.isArray(i)&&i.length==1&&i[0]instanceof j?i[0]:en(t,an(i),!1)}return e}function nn(e){let t=e.startState,n=t.facet(yt),r=e;for(let i=n.length-1;i>=0;i--){let a=n[i](e);a&&Object.keys(a).length&&(r=Tt(r,Et(t,a,e.changes.newLength),!0))}return r==e?e:j.create(t,e.changes,e.selection,r.effects,r.annotations,r.scrollIntoView)}var rn=[];function an(e){return e==null?rn:Array.isArray(e)?e:[e]}var on=(function(e){return e[e.Word=0]=`Word`,e[e.Space=1]=`Space`,e[e.Other=2]=`Other`,e})(on||={}),sn=/[\u00df\u0587\u0590-\u05f4\u0600-\u06ff\u3040-\u309f\u30a0-\u30ff\u3400-\u4db5\u4e00-\u9fcc\uac00-\ud7af]/,cn;try{cn=RegExp(`[\\p{Alphabetic}\\p{Number}_]`,`u`)}catch{}function ln(e){if(cn)return cn.test(e);for(let t=0;t<e.length;t++){let n=e[t];if(/\w/.test(n)||n>``&&(n.toUpperCase()!=n.toLowerCase()||sn.test(n)))return!0}return!1}function un(e){return t=>{if(!/\S/.test(t))return on.Space;if(ln(t))return on.Word;for(let n=0;n<e.length;n++)if(t.indexOf(e[n])>-1)return on.Word;return on.Other}}var M=class e{constructor(e,t,n,r,i,a){this.config=e,this.doc=t,this.selection=n,this.values=r,this.status=e.statusTemplate.slice(),this.computeSlot=i,a&&(a._state=this);for(let e=0;e<this.config.dynamicSlots.length;e++)ft(this,e<<1);this.computeSlot=null}field(e,t=!0){let n=this.config.address[e.id];if(n==null){if(t)throw RangeError(`Field is not present in this state`)}else return ft(this,n),pt(this,n)}update(...e){return en(this,e,!0)}applyTransaction(t){let n=this.config,{base:r,compartments:i}=n,a;for(let e of t.effects)e.is(ct.reconfigure)?(n&&=(i=new Map,n.compartments.forEach((e,t)=>i.set(t,e)),null),i.set(e.value.compartment,e.value.extension)):e.is(A.reconfigure)?(n=null,r=e.value):e.is(A.appendConfig)&&(n=null,r=an(r).concat(e.value));n?a=t.startState.values.slice():(n=ut.resolve(r,i,this),a=new e(n,this.doc,this.selection,n.dynamicSlots.map(()=>null),(e,t)=>t.reconfigure(e,this),null).values);let o=t.startState.facet(ht)?t.newSelection:t.newSelection.asSingle();new e(n,t.newDoc,o,a,(e,n)=>n.update(e,t),t)}replaceSelection(e){return typeof e==`string`&&(e=this.toText(e)),this.changeByRange(t=>({changes:{from:t.from,to:t.to,insert:e},range:O.cursor(t.from+e.length,-1)}))}changeByRange(e){let t=this.selection,n=e(t.ranges[0]),r=this.changes(n.changes),i=[n.range],a=an(n.effects);for(let n=1;n<t.ranges.length;n++){let o=e(t.ranges[n]),s=this.changes(o.changes),c=s.map(r);for(let e=0;e<n;e++)i[e]=i[e].map(c);let l=r.mapDesc(s,!0);i.push(o.range.map(l)),r=r.compose(c),a=A.mapEffects(a,c).concat(A.mapEffects(an(o.effects),l))}return{changes:r,selection:O.create(i,t.mainIndex),effects:a}}changes(t=[]){return t instanceof he?t:he.of(t,this.doc.length,this.facet(e.lineSeparator))}toText(t){return w.of(t.split(this.facet(e.lineSeparator)||fe))}sliceDoc(e=0,t=this.doc.length){return this.doc.sliceString(e,t,this.lineBreak)}facet(e){let t=this.config.address[e.id];return t==null?e.default:(ft(this,t),pt(this,t))}toJSON(e){let t={doc:this.sliceDoc(),selection:this.selection.toJSON()};if(e)for(let n in e){let r=e[n];r instanceof rt&&this.config.address[r.id]!=null&&(t[n]=r.spec.toJSON(this.field(e[n]),this))}return t}static fromJSON(t,n={},r){if(!t||typeof t.doc!=`string`)throw RangeError(`Invalid JSON representation for EditorState`);let i=[];if(r){for(let e in r)if(Object.prototype.hasOwnProperty.call(t,e)){let n=r[e],a=t[e];i.push(n.init(e=>n.spec.fromJSON(a,e)))}}return e.create({doc:t.doc,selection:O.fromJSON(t.selection),extensions:n.extensions?i.concat([n.extensions]):i})}static create(t={}){let n=ut.resolve(t.extensions||[],new Map),r=t.doc instanceof w?t.doc:w.of((t.doc||``).split(n.staticFacet(e.lineSeparator)||fe)),i=t.selection?t.selection instanceof O?t.selection:O.single(t.selection.anchor,t.selection.head):O.single(0);return Se(i,r.length),n.staticFacet(ht)||(i=i.asSingle()),new e(n,r,i,n.dynamicSlots.map(()=>null),(e,t)=>t.create(e),null)}get tabSize(){return this.facet(e.tabSize)}get lineBreak(){return this.facet(e.lineSeparator)||`
`}get readOnly(){return this.facet(bt)}phrase(t,...n){for(let n of this.facet(e.phrases))if(Object.prototype.hasOwnProperty.call(n,t)){t=n[t];break}return n.length&&(t=t.replace(/\$(\$|\d*)/g,(e,t)=>{if(t==`$`)return`$`;let r=+(t||1);return!r||r>n.length?e:n[r-1]})),t}languageDataAt(e,t,n=-1){let r=[];for(let i of this.facet(mt))for(let a of i(this,t,n))Object.prototype.hasOwnProperty.call(a,e)&&r.push(a[e]);return r}charCategorizer(e){let t=this.languageDataAt(`wordChars`,e);return un(t.length?t[0]:``)}wordAt(e){let{text:t,from:n,length:r}=this.doc.lineAt(e),i=this.charCategorizer(e),a=e-n,o=e-n;for(;a>0;){let e=E(t,a,!1);if(i(t.slice(e,a))!=on.Word)break;a=e}for(;o<r;){let e=E(t,o);if(i(t.slice(o,e))!=on.Word)break;o=e}return a==o?null:O.range(a+n,o+n)}};M.allowMultipleSelections=ht,M.tabSize=k.define({combine:e=>e.length?e[0]:4}),M.lineSeparator=gt,M.readOnly=bt,M.phrases=k.define({compare(e,t){let n=Object.keys(e),r=Object.keys(t);return n.length==r.length&&n.every(n=>e[n]==t[n])}}),M.languageData=mt,M.changeFilter=_t,M.transactionFilter=vt,M.transactionExtender=yt,ct.reconfigure=A.define();function dn(e,t,n={}){let r={};for(let t of e)for(let e of Object.keys(t)){let i=t[e],a=r[e];if(a===void 0)r[e]=i;else if(a!==i&&i!==void 0){if(Object.hasOwnProperty.call(n,e))r[e]=n[e](a,i);else throw Error(`Config merge conflict for field `+e)}}for(let e in t)r[e]===void 0&&(r[e]=t[e]);return r}var fn=class{eq(e){return this==e}range(e,t=e){return mn.create(e,t,this)}};fn.prototype.startSide=fn.prototype.endSide=0,fn.prototype.point=!1,fn.prototype.mapMode=pe.TrackDel;function pn(e,t){return e==t||e.constructor==t.constructor&&e.eq(t)}var mn=class e{constructor(e,t,n){this.from=e,this.to=t,this.value=n}static create(t,n,r){return new e(t,n,r)}};function hn(e,t){return e.from-t.from||e.value.startSide-t.value.startSide}var gn=class e{constructor(e,t,n,r){this.from=e,this.to=t,this.value=n,this.maxPoint=r}get length(){return _n(this.to)}findIndex(e,t,n,r=0){let i=n?this.to:this.from;for(let a=r,o=i.length;;){if(a==o)return a;let r=a+o>>1,s=i[r]-e||(n?this.value[r].endSide:this.value[r].startSide)-t;if(r==a)return s>=0?a:o;s>=0?o=r:a=r+1}}between(e,t,n,r){for(let i=this.findIndex(t,-1e9,!0),a=this.findIndex(n,1e9,!1,i);i<a;i++)if(r(this.from[i]+e,this.to[i]+e,this.value[i])===!1)return!1}map(t,n,r,i,a){let o=[],s=[],c=[],l=-1,u=-1;e:for(let e=0;e<this.value.length;e++){let d=this.value[e],f=this.from[e]+t,p=this.to[e]+t,m,h;if(f==p){let e=n.mapPos(f,d.startSide,d.mapMode);if(e==null||(m=h=e,d.startSide!=d.endSide&&(h=n.mapPos(f,d.endSide))<m))continue}else if(m=n.mapPos(f,d.startSide),h=n.mapPos(p,d.endSide),m>h||m==h&&d.startSide>0&&d.endSide<=0)continue;if(!((h-m||d.endSide-d.startSide)<0)){if(l<0&&(l=m),d.point&&(u=Math.max(u,h-m)),(m-r||d.startSide-i)>=0)o.push(d),s.push(m-l),c.push(h-l),r=h,i=d.endSide;else{if(m==h)for(let e=o.length;e>0;e--){if((m-(c[e-1]+l)||d.startSide-o[e-1].endSide)>=0){o.splice(e,0,d),s.splice(e,0,m-l),c.splice(e,0,h-l);continue e}if((m-(s[e-1]+l)||d.endSide-o[e-1].startSide)>0)break}a(m,h,d)}}}return{mapped:o.length?new e(s,c,o,u):null,pos:l}}},N=class e{constructor(e,t,n,r){this.chunkPos=e,this.chunk=t,this.nextLayer=n,this.maxPoint=r}static create(t,n,r,i){return new e(t,n,r,i)}get length(){let e=this.chunk.length-1;return e<0?0:Math.max(this.chunkEnd(e),this.nextLayer.length)}get size(){if(this.isEmpty)return 0;let e=this.nextLayer.size;for(let t of this.chunk)e+=t.value.length;return e}chunkEnd(e){return this.chunkPos[e]+this.chunk[e].length}update(t){let{add:n=[],sort:r=!1,filterFrom:i=0,filterTo:a=this.length}=t,o=t.filter;if(n.length==0&&!o)return this;if(r&&(n=n.slice().sort(hn)),this.isEmpty)return n.length?e.of(n):this;let s=new xn(this,null,-1).goto(0),c=0,l=[],u=new yn;for(;s.value||c<n.length;)if(c<n.length&&(s.from-n[c].from||s.startSide-n[c].value.startSide)>=0){let e=n[c++];u.addInner(e.from,e.to,e.value,!1)||l.push(e)}else s.rangeIndex==1&&s.chunkIndex<this.chunk.length&&(c==n.length||this.chunkEnd(s.chunkIndex)<n[c].from)&&(!o||i>this.chunkEnd(s.chunkIndex)||a<this.chunkPos[s.chunkIndex])&&u.addChunk(this.chunkPos[s.chunkIndex],this.chunk[s.chunkIndex])?s.nextChunk():((!o||i>s.to||a<s.from||o(s.from,s.to,s.value))&&(u.addInner(s.from,s.to,s.value,!1)||l.push(mn.create(s.from,s.to,s.value))),s.next());return u.finishInner(this.nextLayer.isEmpty&&!l.length?e.empty:this.nextLayer.update({add:l,filter:o,filterFrom:i,filterTo:a}))}map(t){if(t.empty||this.isEmpty)return this;let n=[],r=[],i=-1,a,o=(e,t,n)=>{(a||=new yn).addRange(e,t,n,!1)};for(let e=0;e<this.chunk.length;e++){let a=this.chunkPos[e],s=this.chunk[e],c=t.touchesRange(a,a+s.length);if(c===!1)i=Math.max(i,s.maxPoint),n.push(s),r.push(t.mapPos(a));else if(c===!0){let[e,c]=n.length?[_n(r)+_n(n).length,_n(_n(n).value).endSide]:[-1,-1],{mapped:l,pos:u}=s.map(a,t,e,c,o);l&&(i=Math.max(i,l.maxPoint),n.push(l),r.push(u))}}let s=this.nextLayer.map(t);return a&&(s=a.finishInner(s)),n.length==0?s:new e(r,n,s||e.empty,i)}between(e,t,n){if(!this.isEmpty){for(let r=0;r<this.chunk.length;r++){let i=this.chunkPos[r],a=this.chunk[r];if(t>=i&&e<=i+a.length&&a.between(i,e-i,t-i,n)===!1)return}this.nextLayer.between(e,t,n)}}iter(e=0){return Sn.from([this]).goto(e)}get isEmpty(){return this.nextLayer==this}static iter(e,t=0){return Sn.from(e).goto(t)}static compare(e,t,n,r,i=-1){let a=e.filter(e=>e.maxPoint>0||!e.isEmpty&&e.maxPoint>=i),o=t.filter(e=>e.maxPoint>0||!e.isEmpty&&e.maxPoint>=i),s=bn(a,o,n),c=new wn(a,s,i),l=new wn(o,s,i);n.iterGaps((e,t,n)=>Tn(c,e,l,t,n,r)),n.empty&&n.length==0&&Tn(c,0,l,0,0,r)}static eq(e,t,n=0,r){r??=1e9-1;let i=e.filter(e=>!e.isEmpty&&t.indexOf(e)<0),a=t.filter(t=>!t.isEmpty&&e.indexOf(t)<0);if(i.length!=a.length)return!1;if(!i.length)return!0;let o=bn(i,a),s=new wn(i,o,0).goto(n),c=new wn(a,o,0).goto(n);for(;;){if(s.to!=c.to||!En(s.active,c.active)||s.point&&(!c.point||!pn(s.point,c.point)))return!1;if(s.to>r)return!0;s.next(),c.next()}}static spans(e,t,n,r,i=-1){let a=new wn(e,null,i).goto(t),o=t,s=a.openStart;for(;;){let e=Math.min(a.to,n);if(a.point){let n=a.activeForPoint(a.to),i=a.pointFrom<t?n.length+1:a.point.startSide<0?n.length:Math.min(n.length,s);r.point(o,e,a.point,n,i,a.pointRank),s=Math.min(a.openEnd(e),n.length)}else e>o&&(r.span(o,e,a.active,s),s=a.openEnd(e));if(a.to>n)return s+(a.point&&a.to>n?1:0);o=a.to,a.next()}}static of(e,t=!1){let n=new yn;for(let r of e instanceof mn?[e]:t?vn(e):e)n.add(r.from,r.to,r.value);return n.finish()}static join(t){if(!t.length)return e.empty;let n=_n(t);for(let r=t.length-2;r>=0;r--)for(let i=t[r];i!=e.empty;i=i.nextLayer)n=new e(i.chunkPos,i.chunk,n,Math.max(i.maxPoint,n.maxPoint));return n}};N.empty=new N([],[],null,-1);function _n(e){return e[e.length-1]}function vn(e){if(e.length>1)for(let t=e[0],n=1;n<e.length;n++){let r=e[n];if(hn(t,r)>0)return e.slice().sort(hn);t=r}return e}N.empty.nextLayer=N.empty;var yn=class e{finishChunk(e){this.chunks.push(new gn(this.from,this.to,this.value,this.maxPoint)),this.chunkPos.push(this.chunkStart),this.chunkStart=-1,this.setMaxPoint=Math.max(this.setMaxPoint,this.maxPoint),this.maxPoint=-1,e&&(this.from=[],this.to=[],this.value=[])}constructor(){this.chunks=[],this.chunkPos=[],this.chunkStart=-1,this.last=null,this.lastFrom=-1e9,this.lastTo=-1e9,this.from=[],this.to=[],this.value=[],this.maxPoint=-1,this.setMaxPoint=-1,this.nextLayer=null}add(e,t,n){this.addRange(e,t,n,!0)}addRange(t,n,r,i){this.addInner(t,n,r,i)||(this.nextLayer||=new e).addRange(t,n,r,i)}addInner(e,t,n,r){let i=e-this.lastTo||n.startSide-this.last.endSide;if(r&&i<=0&&(e-this.lastFrom||n.startSide-this.last.startSide)<0)throw Error("Ranges must be added sorted by `from` position and `startSide`");return i<0?!1:(this.from.length==250&&this.finishChunk(!0),this.chunkStart<0&&(this.chunkStart=e),this.from.push(e-this.chunkStart),this.to.push(t-this.chunkStart),this.last=n,this.lastFrom=e,this.lastTo=t,this.value.push(n),n.point&&(this.maxPoint=Math.max(this.maxPoint,t-e)),!0)}addChunk(e,t){if((e-this.lastTo||t.value[0].startSide-this.last.endSide)<0)return!1;this.from.length&&this.finishChunk(!0),this.setMaxPoint=Math.max(this.setMaxPoint,t.maxPoint),this.chunks.push(t),this.chunkPos.push(e);let n=t.value.length-1;return this.last=t.value[n],this.lastFrom=t.from[n]+e,this.lastTo=t.to[n]+e,!0}finish(){return this.finishInner(N.empty)}finishInner(e){if(this.from.length&&this.finishChunk(!1),this.chunks.length==0)return e;let t=N.create(this.chunkPos,this.chunks,this.nextLayer?this.nextLayer.finishInner(e):e,this.setMaxPoint);return this.from=null,t}};function bn(e,t,n){let r=new Map;for(let t of e)for(let e=0;e<t.chunk.length;e++)t.chunk[e].maxPoint<=0&&r.set(t.chunk[e],t.chunkPos[e]);let i=new Set;for(let e of t)for(let t=0;t<e.chunk.length;t++){let a=r.get(e.chunk[t]);a!=null&&(n?n.mapPos(a):a)==e.chunkPos[t]&&!n?.touchesRange(a,a+e.chunk[t].length)&&i.add(e.chunk[t])}return i}var xn=class{constructor(e,t,n,r=0){this.layer=e,this.skip=t,this.minPoint=n,this.rank=r}get startSide(){return this.value?this.value.startSide:0}get endSide(){return this.value?this.value.endSide:0}goto(e,t=-1e9){return this.chunkIndex=this.rangeIndex=0,this.gotoInner(e,t,!1),this}gotoInner(e,t,n){for(;this.chunkIndex<this.layer.chunk.length;){let t=this.layer.chunk[this.chunkIndex];if(!(this.skip&&this.skip.has(t)||this.layer.chunkEnd(this.chunkIndex)<e||t.maxPoint<this.minPoint))break;this.chunkIndex++,n=!1}if(this.chunkIndex<this.layer.chunk.length){let r=this.layer.chunk[this.chunkIndex].findIndex(e-this.layer.chunkPos[this.chunkIndex],t,!0);(!n||this.rangeIndex<r)&&this.setRangeIndex(r)}this.next()}forward(e,t){(this.to-e||this.endSide-t)<0&&this.gotoInner(e,t,!0)}next(){for(;;)if(this.chunkIndex==this.layer.chunk.length){this.from=this.to=1e9,this.value=null;break}else{let e=this.layer.chunkPos[this.chunkIndex],t=this.layer.chunk[this.chunkIndex],n=e+t.from[this.rangeIndex];if(this.from=n,this.to=e+t.to[this.rangeIndex],this.value=t.value[this.rangeIndex],this.setRangeIndex(this.rangeIndex+1),this.minPoint<0||this.value.point&&this.to-this.from>=this.minPoint)break}}setRangeIndex(e){if(e==this.layer.chunk[this.chunkIndex].value.length){if(this.chunkIndex++,this.skip)for(;this.chunkIndex<this.layer.chunk.length&&this.skip.has(this.layer.chunk[this.chunkIndex]);)this.chunkIndex++;this.rangeIndex=0}else this.rangeIndex=e}nextChunk(){this.chunkIndex++,this.rangeIndex=0,this.next()}compare(e){return this.from-e.from||this.startSide-e.startSide||this.rank-e.rank||this.to-e.to||this.endSide-e.endSide}},Sn=class e{constructor(e){this.heap=e}static from(t,n=null,r=-1){let i=[];for(let e=0;e<t.length;e++)for(let a=t[e];!a.isEmpty;a=a.nextLayer)a.maxPoint>=r&&i.push(new xn(a,n,r,e));return i.length==1?i[0]:new e(i)}get startSide(){return this.value?this.value.startSide:0}goto(e,t=-1e9){for(let n of this.heap)n.goto(e,t);for(let e=this.heap.length>>1;e>=0;e--)Cn(this.heap,e);return this.next(),this}forward(e,t){for(let n of this.heap)n.forward(e,t);for(let e=this.heap.length>>1;e>=0;e--)Cn(this.heap,e);(this.to-e||this.value.endSide-t)<0&&this.next()}next(){if(this.heap.length==0)this.from=this.to=1e9,this.value=null,this.rank=-1;else{let e=this.heap[0];this.from=e.from,this.to=e.to,this.value=e.value,this.rank=e.rank,e.value&&e.next(),Cn(this.heap,0)}}};function Cn(e,t){for(let n=e[t];;){let r=(t<<1)+1;if(r>=e.length)break;let i=e[r];if(r+1<e.length&&i.compare(e[r+1])>=0&&(i=e[r+1],r++),n.compare(i)<0)break;e[r]=n,e[t]=i,t=r}}var wn=class{constructor(e,t,n){this.minPoint=n,this.active=[],this.activeTo=[],this.activeRank=[],this.minActive=-1,this.point=null,this.pointFrom=0,this.pointRank=0,this.to=-1e9,this.endSide=0,this.openStart=-1,this.cursor=Sn.from(e,t,n)}goto(e,t=-1e9){return this.cursor.goto(e,t),this.active.length=this.activeTo.length=this.activeRank.length=0,this.minActive=-1,this.to=e,this.endSide=t,this.openStart=-1,this.next(),this}forward(e,t){for(;this.minActive>-1&&(this.activeTo[this.minActive]-e||this.active[this.minActive].endSide-t)<0;)this.removeActive(this.minActive);this.cursor.forward(e,t)}removeActive(e){er(this.active,e),er(this.activeTo,e),er(this.activeRank,e),this.minActive=nr(this.active,this.activeTo)}addActive(e){let t=0,{value:n,to:r,rank:i}=this.cursor;for(;t<this.activeRank.length&&(i-this.activeRank[t]||r-this.activeTo[t])>0;)t++;tr(this.active,t,n),tr(this.activeTo,t,r),tr(this.activeRank,t,i),e&&tr(e,t,this.cursor.from),this.minActive=nr(this.active,this.activeTo)}next(){let e=this.to,t=this.point;this.point=null;let n=this.openStart<0?[]:null;for(;;){let r=this.minActive;if(r>-1&&(this.activeTo[r]-this.cursor.from||this.active[r].endSide-this.cursor.startSide)<0){if(this.activeTo[r]>e){this.to=this.activeTo[r],this.endSide=this.active[r].endSide;break}this.removeActive(r),n&&er(n,r)}else if(!this.cursor.value){this.to=this.endSide=1e9;break}else if(this.cursor.from>e){this.to=this.cursor.from,this.endSide=this.cursor.startSide;break}else{let e=this.cursor.value;if(!e.point)this.addActive(n),this.cursor.next();else if(t&&this.cursor.to==this.to&&this.cursor.from<this.cursor.to)this.cursor.next();else{this.point=e,this.pointFrom=this.cursor.from,this.pointRank=this.cursor.rank,this.to=this.cursor.to,this.endSide=e.endSide,this.cursor.next(),this.forward(this.to,this.endSide);break}}}if(n){this.openStart=0;for(let t=n.length-1;t>=0&&n[t]<e;t--)this.openStart++}}activeForPoint(e){if(!this.active.length)return this.active;let t=[];for(let n=this.active.length-1;n>=0&&!(this.activeRank[n]<this.pointRank);n--)(this.activeTo[n]>e||this.activeTo[n]==e&&this.active[n].endSide>=this.point.endSide)&&t.push(this.active[n]);return t.reverse()}openEnd(e){let t=0;for(let n=this.activeTo.length-1;n>=0&&this.activeTo[n]>e;n--)t++;return t}};function Tn(e,t,n,r,i,a){e.goto(t),n.goto(r);let o=r+i,s=r,c=r-t,l=!!a.boundChange;for(let t=!1;;){let r=e.to+c-n.to,i=r||e.endSide-n.endSide,u=i<0?e.to+c:n.to,d=Math.min(u,o);if(e.point||n.point?(e.point&&n.point&&pn(e.point,n.point)&&En(e.activeForPoint(e.to),n.activeForPoint(n.to))||a.comparePoint(s,d,e.point,n.point),t=!1):(t&&=(a.boundChange(s),!1),d>s&&!En(e.active,n.active)&&a.compareRange(s,d,e.active,n.active),l&&d<o&&(r||e.openEnd(u)!=n.openEnd(u))&&(t=!0)),u>o)break;s=u,i<=0&&e.next(),i>=0&&n.next()}}function En(e,t){if(e.length!=t.length)return!1;for(let n=0;n<e.length;n++)if(e[n]!=t[n]&&!pn(e[n],t[n]))return!1;return!0}function er(e,t){for(let n=t,r=e.length-1;n<r;n++)e[n]=e[n+1];e.pop()}function tr(e,t,n){for(let n=e.length-1;n>=t;n--)e[n+1]=e[n];e[t]=n}function nr(e,t){let n=-1,r=1e9;for(let i=0;i<t.length;i++)(t[i]-r||e[i].endSide-e[n].endSide)<0&&(n=i,r=t[i]);return n}function rr(e,t,n=e.length){let r=0;for(let i=0;i<n&&i<e.length;)e.charCodeAt(i)==9?(r+=t-r%t,i++):(r++,i=E(e,i));return r}function ir(e,t,n,r){for(let r=0,i=0;;){if(i>=t)return r;if(r==e.length)break;i+=e.charCodeAt(r)==9?n-i%n:1,r=E(e,r)}return r===!0?-1:e.length}var ar=`ͼ`,or=typeof Symbol>`u`?`__ͼ`:Symbol.for(ar),sr=typeof Symbol>`u`?`__styleSet`+Math.floor(Math.random()*1e8):Symbol(`styleSet`),cr=typeof globalThis<`u`?globalThis:typeof window<`u`?window:{},lr=class{constructor(e,t){this.rules=[];let{finish:n}=t||{};function r(e,t,i,a){let o=[],s=/^@(\w+)\b/.exec(e[0]),c=s&&s[1]==`keyframes`;if(s&&t==null)return i.push(e[0]+`;`);for(let n in t){let a=t[n];if(/&/.test(n))r(n.split(/,\s*/).map(t=>e.map(e=>t.replace(/&/,e))).reduce((e,t)=>e.concat(t)),a,i);else if(a&&typeof a==`object`){if(!s)throw RangeError(`The value of a property (`+n+`) should be a primitive value.`);r(ur(n),a,o,c)}else a!=null&&(/^--/.test(n)||(n=n.replace(/_.*/,``).replace(/[A-Z]/g,e=>`-`+e.toLowerCase())),o.push(n+`: `+a+`;`))}(o.length||c)&&i.push((n&&!s&&!a?e.map(n):e).join(`, `)+` {`+o.join(` `)+`}`)}for(let t in e)r(ur(t),e[t],this.rules)}getRules(){return this.rules.join(`
`)}static newName(){let e=cr[or]||1;return cr[or]=e+1,ar+e.toString(36)}static mount(e,t,n){let r=e[sr],i=n&&n.nonce;r?i&&r.setNonce(i):r=new fr(e,i),r.mount(Array.isArray(t)?t:[t],e)}};function ur(e){if(/^@/.test(e))return[e];let t=[],n=0,r=null,i=0,a=0;for(let o=0;o<e.length;o++){let s=e[o];s==`\\`?o++:s==`"`||s==`'`?s==r?r=!1:r||=s:(s==`[`||s==`(`)&&!r?n++:(s==`]`||s==`)`)&&!r?n--:s==`,`&&!n&&!r&&(t.push(e.slice(a,i)),a=o+1),/\S/.test(s)?i=o+1:o==a&&a++}return t.push(e.slice(a,i)),t}for(var dr=new Map,fr=class{constructor(e,t){let n=e.ownerDocument||e,r=n.defaultView;if(!e.head&&e.adoptedStyleSheets&&r.CSSStyleSheet){let t=dr.get(n);if(t)return e[sr]=t;this.sheet=new r.CSSStyleSheet,dr.set(n,this)}else this.styleTag=n.createElement(`style`),t&&this.styleTag.setAttribute(`nonce`,t);this.modules=[],e[sr]=this}mount(e,t){let n=this.sheet,r=0,i=0,a=!1;for(let t=0;t<e.length;t++){let o=e[t],s=this.modules.indexOf(o);if(s<i&&s>-1&&(this.modules.splice(s,1),a=!0,i--,s=-1),s==-1){if(this.modules.splice(i++,0,o),a=!0,n)for(let e=0;e<o.rules.length;e++)n.insertRule(o.rules[e],r++)}else{for(;i<s;)r+=this.modules[i++].rules.length;r+=o.rules.length,i++}}if(n)t.adoptedStyleSheets.indexOf(this.sheet)<0&&(t.adoptedStyleSheets=[this.sheet,...t.adoptedStyleSheets]);else{if(a){let e=``;for(let t=0;t<this.modules.length;t++)e+=this.modules[t].getRules()+`
`;this.styleTag.textContent=e}let e=t.head||t;this.styleTag.parentNode!=e&&e.insertBefore(this.styleTag,e.firstChild)}}setNonce(e){this.styleTag&&this.styleTag.getAttribute(`nonce`)!=e&&this.styleTag.setAttribute(`nonce`,e)}},pr={8:`Backspace`,9:`Tab`,10:`Enter`,12:`NumLock`,13:`Enter`,16:`Shift`,17:`Control`,18:`Alt`,20:`CapsLock`,27:`Escape`,32:` `,33:`PageUp`,34:`PageDown`,35:`End`,36:`Home`,37:`ArrowLeft`,38:`ArrowUp`,39:`ArrowRight`,40:`ArrowDown`,44:`PrintScreen`,45:`Insert`,46:`Delete`,59:`;`,61:`=`,91:`Meta`,92:`Meta`,106:`*`,107:`+`,108:`,`,109:`-`,110:`.`,111:`/`,144:`NumLock`,145:`ScrollLock`,160:`Shift`,161:`Shift`,162:`Control`,163:`Control`,164:`Alt`,165:`Alt`,173:`-`,186:`;`,187:`=`,188:`,`,189:`-`,190:`.`,191:`/`,192:"`",219:`[`,220:`\\`,221:`]`,222:`'`},mr={48:`)`,49:`!`,50:`@`,51:`#`,52:`$`,53:`%`,54:`^`,55:`&`,56:`*`,57:`(`,59:`:`,61:`+`,173:`_`,186:`:`,187:`+`,188:`<`,189:`_`,190:`>`,191:`?`,192:`~`,219:`{`,220:`|`,221:`}`,222:`"`},hr=typeof navigator<`u`&&/Mac/.test(navigator.platform),gr=typeof navigator<`u`&&/MSIE \d|Trident\/(?:[7-9]|\d{2,})\..*rv:(\d+)/.exec(navigator.userAgent),P=0;P<10;P++)pr[48+P]=pr[96+P]=String(P);for(var P=1;P<=24;P++)pr[P+111]=`F`+P;for(var P=65;P<=90;P++)pr[P]=String.fromCharCode(P+32),mr[P]=String.fromCharCode(P);for(var _r in pr)mr.hasOwnProperty(_r)||(mr[_r]=pr[_r]);function vr(e){var t=!(hr&&e.metaKey&&e.shiftKey&&!e.ctrlKey&&!e.altKey||gr&&e.shiftKey&&e.key&&e.key.length==1||e.key==`Unidentified`)&&e.key||(e.shiftKey?mr:pr)[e.keyCode]||e.key||`Unidentified`;return t==`Esc`&&(t=`Escape`),t==`Del`&&(t=`Delete`),t==`Left`&&(t=`ArrowLeft`),t==`Up`&&(t=`ArrowUp`),t==`Right`&&(t=`ArrowRight`),t==`Down`&&(t=`ArrowDown`),t}var F=typeof navigator<`u`?navigator:{userAgent:``,vendor:``,platform:``},yr=typeof document<`u`?document:{documentElement:{style:{}}},br=/Edge\/(\d+)/.exec(F.userAgent),xr=/MSIE \d/.test(F.userAgent),Sr=/Trident\/(?:[7-9]|\d{2,})\..*rv:(\d+)/.exec(F.userAgent),Cr=!!(xr||Sr||br),wr=!Cr&&/gecko\/(\d+)/i.test(F.userAgent),Tr=!Cr&&/Chrome\/(\d+)/.exec(F.userAgent),Er=`webkitFontSmoothing`in yr.documentElement.style,ei=!Cr&&/Apple Computer/.test(F.vendor),ti=ei&&(/Mobile\/\w+/.test(F.userAgent)||F.maxTouchPoints>2),I={mac:ti||/Mac/.test(F.platform),windows:/Win/.test(F.platform),linux:/Linux|X11/.test(F.platform),ie:Cr,ie_version:xr?yr.documentMode||6:Sr?+Sr[1]:br?+br[1]:0,gecko:wr,gecko_version:wr?+(/Firefox\/(\d+)/.exec(F.userAgent)||[0,0])[1]:0,chrome:!!Tr,chrome_version:Tr?+Tr[1]:0,ios:ti,android:/Android\b/.test(F.userAgent),webkit:Er,webkit_version:Er?+(/\bAppleWebKit\/(\d+)/.exec(F.userAgent)||[0,0])[1]:0,safari:ei,safari_version:ei?+(/\bVersion\/(\d+(\.\d+)?)/.exec(F.userAgent)||[0,0])[1]:0,tabSize:yr.documentElement.style.tabSize==null?`-moz-tab-size`:`tab-size`};function ni(e,t){for(let n in e)n==`class`&&t.class?t.class+=` `+e.class:n==`style`&&t.style?t.style+=`;`+e.style:t[n]=e[n];return t}var ri=Object.create(null);function ii(e,t,n){if(e==t)return!0;e||=ri,t||=ri;let r=Object.keys(e),i=Object.keys(t);if(+r.length!=+i.length)return!1;for(let a of r)if(a!=n&&(i.indexOf(a)==-1||e[a]!==t[a]))return!1;return!0}function ai(e,t){for(let n=e.attributes.length-1;n>=0;n--){let r=e.attributes[n].name;t[r]??e.removeAttribute(r)}for(let n in t){let r=t[n];n==`style`?e.style.cssText=r:e.getAttribute(n)!=r&&e.setAttribute(n,r)}}function oi(e,t,n){let r=!1;if(t)for(let i in t)n&&i in n||(r=!0,i==`style`?e.style.cssText=``:e.removeAttribute(i));if(n)for(let i in n)t&&t[i]==n[i]||(r=!0,i==`style`?e.style.cssText=n[i]:e.setAttribute(i,n[i]));return r}function si(e){let t=Object.create(null);for(let n=0;n<e.attributes.length;n++){let r=e.attributes[n];t[r.name]=r.value}return t}var ci=class{eq(e){return!1}updateDOM(e,t,n){return!1}compare(e){return this==e||this.constructor==e.constructor&&this.eq(e)}get estimatedHeight(){return-1}get lineBreaks(){return 0}ignoreEvent(e){return!0}coordsAt(e,t,n){return null}get isHidden(){return!1}get editable(){return!1}destroy(e){}},L=(function(e){return e[e.Text=0]=`Text`,e[e.WidgetBefore=1]=`WidgetBefore`,e[e.WidgetAfter=2]=`WidgetAfter`,e[e.WidgetRange=3]=`WidgetRange`,e})(L||={}),R=class extends fn{constructor(e,t,n,r){super(),this.startSide=e,this.endSide=t,this.widget=n,this.spec=r}get heightRelevant(){return!1}static mark(e){return new li(e)}static widget(e){let t=Math.max(-1e4,Math.min(1e4,e.side||0)),n=!!e.block;return t+=n&&!e.inlineOrder?t>0?3e8:-4e8:t>0?1e8:-1e8,new di(e,t,t,n,e.widget||null,!1)}static replace(e){let t=!!e.block,n,r;if(e.isBlockGap)n=-5e8,r=4e8;else{let{start:i,end:a}=fi(e,t);n=(i?t?-3e8:-1:5e8)-1,r=(a?t?2e8:1:-6e8)+1}return new di(e,n,r,t,e.widget||null,!0)}static line(e){return new ui(e)}static set(e,t=!1){return N.of(e,t)}hasHeight(){return this.widget?this.widget.estimatedHeight>-1:!1}};R.none=N.empty;var li=class e extends R{constructor(e){let{start:t,end:n}=fi(e);super(t?-1:5e8,n?1:-6e8,null,e),this.tagName=e.tagName||`span`,this.attrs=e.class&&e.attributes?ni(e.attributes,{class:e.class}):e.class?{class:e.class}:e.attributes||ri}eq(t){return this==t||t instanceof e&&this.tagName==t.tagName&&ii(this.attrs,t.attrs)}range(e,t=e){if(e>=t)throw RangeError(`Mark decorations may not be empty`);return super.range(e,t)}};li.prototype.point=!1;var ui=class e extends R{constructor(e){super(-2e8,-2e8,null,e)}eq(t){return t instanceof e&&this.spec.class==t.spec.class&&ii(this.spec.attributes,t.spec.attributes)}range(e,t=e){if(t!=e)throw RangeError(`Line decoration ranges must be zero-length`);return super.range(e,t)}};ui.prototype.mapMode=pe.TrackBefore,ui.prototype.point=!0;var di=class e extends R{constructor(e,t,n,r,i,a){super(t,n,i,e),this.block=r,this.isReplace=a,this.mapMode=r?t<=0?pe.TrackBefore:pe.TrackAfter:pe.TrackDel}get type(){return this.startSide==this.endSide?this.startSide<=0?L.WidgetBefore:L.WidgetAfter:L.WidgetRange}get heightRelevant(){return this.block||!!this.widget&&(this.widget.estimatedHeight>=5||this.widget.lineBreaks>0)}eq(t){return t instanceof e&&pi(this.widget,t.widget)&&this.block==t.block&&this.startSide==t.startSide&&this.endSide==t.endSide}range(e,t=e){if(this.isReplace&&(e>t||e==t&&this.startSide>0&&this.endSide<=0))throw RangeError(`Invalid range for replacement decoration`);if(!this.isReplace&&t!=e)throw RangeError(`Widget decorations can only have zero-length ranges`);return super.range(e,t)}};di.prototype.point=!0;function fi(e,t=!1){let{inclusiveStart:n,inclusiveEnd:r}=e;return n??=e.inclusive,r??=e.inclusive,{start:n??t,end:r??t}}function pi(e,t){return e==t||!!(e&&t&&e.compare(t))}function mi(e,t,n,r=0){let i=n.length-1;i>=0&&n[i]+r>=e?n[i]=Math.max(n[i],t):n.push(e,t)}var hi=class e extends fn{constructor(e,t,n){super(),this.tagName=e,this.attributes=t,this.rank=n}eq(t){return t==this||t instanceof e&&this.tagName==t.tagName&&ii(this.attributes,t.attributes)}static create(t){return new e(t.tagName,t.attributes||ri,t.rank==null?50:Math.max(0,Math.min(t.rank,100)))}static set(e,t=!1){return N.of(e,t)}};hi.prototype.startSide=hi.prototype.endSide=-1;var z=e=>e.nodeType==1,gi=e=>e.nodeType==3;function _i(e){return(e.nodeType==11?e.getSelection?e:e.ownerDocument:e).getSelection()}function vi(e,t){return t?e==t||e.contains(t.nodeType==1?t:t.parentNode):!1}function yi(e,t){if(!t.anchorNode)return!1;try{return vi(e,t.anchorNode)}catch{return!1}}function bi(e){return gi(e)?da(e,0,e.nodeValue.length).getClientRects():z(e)?e.getClientRects():[]}function xi(e,t,n,r){return n?wi(e,t,n,r,-1)||wi(e,t,n,r,1):!1}function Si(e){for(var t=0;;t++)if(!(e=e.previousSibling))return t}function Ci(e){return z(e)&&/^(DIV|P|LI|UL|OL|BLOCKQUOTE|DD|DT|H\d|SECTION|PRE)$/.test(e.nodeName)}function wi(e,t,n,r,i){for(;;){if(e==n&&t==r)return!0;if(t==(i<0?0:Ti(e))){if(e.nodeName==`DIV`)return!1;let n=e.parentNode;if(!n||!z(n))return!1;t=Si(e)+(i<0?0:1),e=n}else if(z(e)){if(e=e.childNodes[t+(i<0?-1:0)],z(e)&&(e.nodeName==`IMG`||e.nodeName==`BR`||e.contentEditable==`false`))return!1;t=i<0?Ti(e):0}else return!1}}function Ti(e){return gi(e)?e.nodeValue.length:e.childNodes.length}function Ei(e,t){let{left:n,right:r}=e;if(n==r)return e;let i=t?n:r;return{left:i,right:i,top:e.top,bottom:e.bottom}}function ea(e,t){let{left:n,right:r,top:i,bottom:a}=e;for(let e of t)e.left!=null&&(n=Math.max(n,e.left)),e.right!=null&&(r=Math.min(r,e.right)),e.top!=null&&(i=Math.max(i,e.top)),e.bottom!=null&&(a=Math.min(a,e.bottom));return{left:n,right:r,top:i,bottom:a}}function ta(e){let t=e.visualViewport;return t?{left:0,right:t.width,top:0,bottom:t.height}:{left:0,right:e.innerWidth,top:0,bottom:e.innerHeight}}function na(e,t){let n=t.width/e.offsetWidth,r=t.height/e.offsetHeight;return(n>.995&&n<1.005||!isFinite(n)||Math.abs(t.width-e.offsetWidth)<1)&&(n=1),(r>.995&&r<1.005||!isFinite(r)||Math.abs(t.height-e.offsetHeight)<1)&&(r=1),{scaleX:n,scaleY:r}}function ra(e,t,n,r,i,a,o,s,c){let l=e.ownerDocument,u=l.defaultView||window;for(let d=e,f=!1;d&&!f;)if(z(d)){let e,p=d==l.body,m=1,h=1,g=!0,_=!0;if(p)e=ta(u);else{let t=getComputedStyle(d);if(/^(fixed|sticky)$/.test(t.position)&&(f=!0),(d.scrollHeight<=d.clientHeight||!/auto|scroll/.test(t.overflowY))&&(_=!1),(d.scrollWidth<=d.clientWidth||!/auto|scroll/.test(t.overflowX))&&(g=!1),!g&&!_){d=d.assignedSlot||d.parentNode;continue}let n=d.getBoundingClientRect();({scaleX:m,scaleY:h}=na(d,n)),e={left:n.left,right:n.left+d.clientWidth*m,top:n.top,bottom:n.top+d.clientHeight*h}}let v=ea(e,n),y=0,b=0;if(_){if(a==`nearest`)t.top<v.top+s?(b=t.top-(v.top+s),r>0&&t.bottom>v.bottom+b&&(b=t.bottom-v.bottom+s)):t.bottom>v.bottom-s&&(b=t.bottom-v.bottom+s,r<0&&t.top-b<v.top&&(b=t.top-(v.top+s)));else{let e=t.bottom-t.top,n=v.bottom-v.top;b=(a==`center`&&e<=n?t.top+e/2-n/2:a==`start`||a==`center`&&r<0?t.top-s:t.bottom-n+s)-v.top}}if(g&&(i==`nearest`?t.left<v.left+o?(y=t.left-(v.left+o),r>0&&t.right>v.right+y&&(y=t.right-v.right+o)):t.right>v.right-o&&(y=t.right-v.right+o,r<0&&t.left<v.left+y&&(y=t.left-(v.left+o))):y=(i==`center`?t.left+(t.right-t.left)/2-(v.right-v.left)/2:i==`start`==c?t.left-o:t.right-(v.right-v.left)+o)-v.left),y||b){if(p)u.scrollBy(y,b);else{let e=0,n=0;if(b){let e=d.scrollTop;d.scrollTop+=b/h,n=(d.scrollTop-e)*h}if(y){let t=d.scrollLeft;d.scrollLeft+=y/m,e=(d.scrollLeft-t)*m}t={left:t.left-e,top:t.top-n,right:t.right-e,bottom:t.bottom-n},e&&Math.abs(e-y)<1&&(i=`nearest`),n&&Math.abs(n-b)<1&&(a=`nearest`)}}if(p)break;(t.top<e.top||t.bottom>e.bottom||t.left<e.left||t.right>e.right)&&(t={left:Math.max(t.left,e.left),right:Math.min(t.right,e.right),top:Math.max(t.top,e.top),bottom:Math.min(t.bottom,e.bottom)}),n=n.filter(e=>!d.contains(e.elt)),d=d.assignedSlot||d.parentNode}else if(d.nodeType==11)d=d.host;else break}function ia(e,t=!0){let n=e.ownerDocument,r=null,i=null;for(let a=e.parentNode;a&&!(a==n.body||(!t||r)&&i);)if(z(a))!i&&a.scrollHeight>a.clientHeight&&/scroll|auto/.test(getComputedStyle(a).overflowY)&&(i=a),t&&!r&&a.scrollWidth>a.clientWidth&&/scroll|auto/.test(getComputedStyle(a).overflowX)&&(r=a),a=a.assignedSlot||a.parentNode;else if(a.nodeType==11)a=a.host;else break;return{x:r,y:i}}var aa=class{constructor(){this.anchorNode=null,this.anchorOffset=0,this.focusNode=null,this.focusOffset=0}eq(e){return this.anchorNode==e.anchorNode&&this.anchorOffset==e.anchorOffset&&this.focusNode==e.focusNode&&this.focusOffset==e.focusOffset}setRange(e){let{anchorNode:t,focusNode:n}=e;this.set(t,Math.min(e.anchorOffset,t?Ti(t):0),n,Math.min(e.focusOffset,n?Ti(n):0))}set(e,t,n,r){this.anchorNode=e,this.anchorOffset=t,this.focusNode=n,this.focusOffset=r}};function oa(e){let t=[];for(let n=e;n;n=n.nodeType==11?n.host:n.parentNode)z(n)&&t.push({node:n,left:n.scrollLeft,top:n.scrollTop});return t}function sa(e,t=!0){for(let{node:n,left:r,top:i}of e)t&&n.scrollTop!=i&&(n.scrollTop=i),n.scrollLeft!=r&&(n.scrollLeft=r)}var ca=null;I.safari&&I.safari_version>=26&&(ca=!1);function la(e){if(e.setActive)return e.setActive();if(ca)return e.focus(ca);let t=oa(e);e.focus(ca==null?{get preventScroll(){return ca={preventScroll:!0},!0}}:void 0),ca||(ca=!1,sa(t))}var ua;function da(e,t,n=t){let r=ua||=document.createRange();return r.setEnd(e,n),r.setStart(e,t),r}function fa(e,t,n,r){let i={key:t,code:t,keyCode:n,which:n,cancelable:!0};r&&({altKey:i.altKey,ctrlKey:i.ctrlKey,shiftKey:i.shiftKey,metaKey:i.metaKey}=r);let a=new KeyboardEvent(`keydown`,i);a.synthetic=!0,e.dispatchEvent(a);let o=new KeyboardEvent(`keyup`,i);return o.synthetic=!0,e.dispatchEvent(o),a.defaultPrevented||o.defaultPrevented}function pa(e){for(;e;){if(e&&(e.nodeType==9||e.nodeType==11&&e.host))return e;e=e.assignedSlot||e.parentNode}return null}function ma(e,t){let n=t.focusNode,r=t.focusOffset;if(!n||t.anchorNode!=n||t.anchorOffset!=r)return!1;for(r=Math.min(r,Ti(n));;)if(r){if(!z(n))return!1;let e=n.childNodes[r-1];e.contentEditable==`false`?r--:(n=e,r=Ti(n))}else if(n==e)return!0;else r=Si(n),n=n.parentNode}function ha(e){return e instanceof Window?e.pageYOffset>Math.max(0,e.document.documentElement.scrollHeight-e.innerHeight-4):e.scrollTop>Math.max(1,e.scrollHeight-e.clientHeight-4)}function ga(e,t){for(let n=e,r=t;;)if(gi(n)&&r>0)return{node:n,offset:r};else if(z(n)&&r>0){if(n.contentEditable==`false`)return null;n=n.childNodes[r-1],r=Ti(n)}else if(n.parentNode&&!Ci(n))r=Si(n),n=n.parentNode;else return null}function _a(e,t){for(let n=e,r=t;;)if(gi(n)&&r<n.nodeValue.length)return{node:n,offset:r};else if(z(n)&&r<n.childNodes.length){if(n.contentEditable==`false`)return null;n=n.childNodes[r],r=0}else if(n.parentNode&&!Ci(n))r=Si(n)+1,n=n.parentNode;else return null}var va=class e{constructor(e,t,n=!0){this.node=e,this.offset=t,this.precise=n}static before(t,n){return new e(t.parentNode,Si(t),n)}static after(t,n){return new e(t.parentNode,Si(t)+1,n)}},B=(function(e){return e[e.LTR=0]=`LTR`,e[e.RTL=1]=`RTL`,e})(B||={}),ya=B.LTR,ba=B.RTL;function xa(e){let t=[];for(let n=0;n<e.length;n++)t.push(1<<e[n]);return t}var Sa=xa(`88888888888888888888888888888888888666888888787833333333337888888000000000000000000000000008888880000000000000000000000000088888888888888888888888888888888888887866668888088888663380888308888800000000000000000000000800000000000000000000000000000008`),Ca=xa(`4444448826627288999999999992222222222222222222222222222222222222222222222229999999999999999999994444444444644222822222222222222222222222222222222222222222222222222222222222222222222222222222222222222222222222222222999999949999999229989999223333333333`),wa=Object.create(null),Ta=[];for(let e of[`()`,`[]`,`{}`]){let t=e.charCodeAt(0),n=e.charCodeAt(1);wa[t]=n,wa[n]=-t}function Ea(e){return e<=247?Sa[e]:1424<=e&&e<=1524?2:1536<=e&&e<=1785?Ca[e-1536]:1774<=e&&e<=2220?4:8192<=e&&e<=8204?256:64336<=e&&e<=65023?4:1}var eo=/[\u0590-\u05f4\u0600-\u06ff\u0700-\u08ac\ufb50-\ufdff]/,to=class{get dir(){return this.level%2?ba:ya}constructor(e,t,n){this.from=e,this.to=t,this.level=n}side(e,t){return this.dir==t==e?this.to:this.from}forward(e,t){return e==(this.dir==t)}static find(e,t,n,r){let i=-1;for(let a=0;a<e.length;a++){let o=e[a];if(o.from<=t&&o.to>=t){if(o.level==n)return a;(i<0||(r==0?e[i].level>o.level:r<0?o.from<t:o.to>t))&&(i=a)}}if(i<0)throw RangeError(`Index out of range`);return i}};function no(e,t){if(e.length!=t.length)return!1;for(let n=0;n<e.length;n++){let r=e[n],i=t[n];if(r.from!=i.from||r.to!=i.to||r.direction!=i.direction||!no(r.inner,i.inner))return!1}return!0}var V=[];function ro(e,t,n,r,i){for(let a=0;a<=r.length;a++){let o=a?r[a-1].to:t,s=a<r.length?r[a].from:n,c=a?256:i;for(let t=o,n=c,r=c;t<s;t++){let i=Ea(e.charCodeAt(t));i==512?i=n:i==8&&r==4&&(i=16),V[t]=i==4?2:i,i&7&&(r=i),n=i}for(let e=o,t=c,r=c;e<s;e++){let i=V[e];if(i==128)e<s-1&&t==V[e+1]&&t&24?i=V[e]=t:V[e]=256;else if(i==64){let i=e+1;for(;i<s&&V[i]==64;)i++;let a=e&&t==8||i<n&&V[i]==8?r==1?1:8:256;for(let t=e;t<i;t++)V[t]=a;e=i-1}else i==8&&r==1&&(V[e]=1);t=i,i&7&&(r=i)}}}function io(e,t,n,r,i){let a=i==1?2:1;for(let o=0,s=0,c=0;o<=r.length;o++){let l=o?r[o-1].to:t,u=o<r.length?r[o].from:n;for(let t=l,n,r,o;t<u;t++)if(r=wa[n=e.charCodeAt(t)]){if(r<0){for(let e=s-3;e>=0;e-=3)if(Ta[e+1]==-r){let n=Ta[e+2],r=n&2?i:n&4?n&1?a:i:0;r&&(V[t]=V[Ta[e]]=r),s=e;break}}else if(Ta.length==189)break;else Ta[s++]=t,Ta[s++]=n,Ta[s++]=c}else if((o=V[t])==2||o==1){let e=o==i;c=+!e;for(let t=s-3;t>=0;t-=3){let n=Ta[t+2];if(n&2)break;if(e)Ta[t+2]|=2;else{if(n&4)break;Ta[t+2]|=4}}}}}function ao(e,t,n,r){for(let i=0,a=r;i<=n.length;i++){let o=i?n[i-1].to:e,s=i<n.length?n[i].from:t;for(let c=o;c<s;){let o=V[c];if(o==256){let o=c+1;for(;;)if(o==s){if(i==n.length)break;o=n[i++].to,s=i<n.length?n[i].from:t}else if(V[o]==256)o++;else break;let l=a==1,u=l==((o<t?V[o]:r)==1)?l?1:2:r;for(let t=o,r=i,a=r?n[r-1].to:e;t>c;)t==a&&(t=n[--r].from,a=r?n[r-1].to:e),V[--t]=u;c=o}else a=o,c++}}}function oo(e,t,n,r,i,a,o){let s=r%2?2:1;if(r%2==i%2)for(let c=t,l=0;c<n;){let t=!0,u=!1;if(l==a.length||c<a[l].from){let e=V[c];e!=s&&(t=!1,u=e==16)}let d=!t&&s==1?[]:null,f=t?r:r+1,p=c;e:for(;;)if(l<a.length&&p==a[l].from){if(u)break;let m=a[l];if(!t)for(let e=m.to,t=l+1;;){if(e==n)break e;if(t<a.length&&a[t].from==e)e=a[t++].to;else if(V[e]==s)break e;else break}l++,d?d.push(m):(m.from>c&&o.push(new to(c,m.from,f)),so(e,m.direction==ya==!(f%2)?r:r+1,i,m.inner,m.from,m.to,o),c=m.to),p=m.to}else if(p==n||(t?V[p]!=s:V[p]==s))break;else p++;d?oo(e,c,p,r+1,i,d,o):c<p&&o.push(new to(c,p,f)),c=p}else for(let c=n,l=a.length;c>t;){let n=!0,u=!1;if(!l||c>a[l-1].to){let e=V[c-1];e!=s&&(n=!1,u=e==16)}let d=!n&&s==1?[]:null,f=n?r:r+1,p=c;e:for(;;)if(l&&p==a[l-1].to){if(u)break;let m=a[--l];if(!n)for(let e=m.from,n=l;;){if(e==t)break e;if(n&&a[n-1].to==e)e=a[--n].from;else if(V[e-1]==s)break e;else break}d?d.push(m):(m.to<c&&o.push(new to(m.to,c,f)),so(e,m.direction==ya==!(f%2)?r:r+1,i,m.inner,m.from,m.to,o),c=m.from),p=m.from}else if(p==t||(n?V[p-1]!=s:V[p-1]==s))break;else p--;d?oo(e,p,c,r+1,i,d,o):p<c&&o.push(new to(p,c,f)),c=p}}function so(e,t,n,r,i,a,o){let s=t%2?2:1;ro(e,i,a,r,s),io(e,i,a,r,s),ao(i,a,r,s),oo(e,i,a,t,n,r,o)}function co(e,t,n){if(!e)return[new to(0,0,+(t==ba))];if(t==ya&&!n.length&&!eo.test(e))return lo(e.length);if(n.length)for(;e.length>V.length;)V[V.length]=256;let r=[],i=t==ya?0:1;return so(e,i,i,n,0,e.length,r),r}function lo(e){return[new to(0,e,0)]}var uo=``;function fo(e,t,n,r,i){if(!e.length)return null;let a=r.head-e.from,o;if(r.head==e.from&&r.assoc<0){if(!i)return null;a=t[o=0].side(!1,n)}else if(r.head==e.to&&r.assoc>0){if(i)return null;a=t[o=t.length-1].side(!0,n)}else o=to.find(t,a,r.bidiLevel??-1,r.assoc);let s=t[o],c=s.side(i,n);if(a==c){let e=o+=i?1:-1;if(e<0||e>=t.length)return null;s=t[o=e],a=s.side(!i,n),c=s.side(i,n)}let l=E(e.text,a,s.forward(i,n));(l<s.from||l>s.to)&&(l=c),uo=e.text.slice(Math.min(a,l),Math.max(a,l));let u=o==(i?t.length-1:0)?null:t[o+(i?1:-1)];if(l==c){if(!u)return i?O.cursor(e.to,1):O.cursor(e.from,-1);if(u.level+ +!i<s.level)return O.cursor(u.side(!i,n)+e.from,u.forward(i,n)?1:-1,u.level)}return O.cursor(l+e.from,s.forward(i,n)?-1:1,s.level)}function po(e,t,n){for(let r=t;r<n;r++){let t=Ea(e.charCodeAt(r));if(t==1)return ya;if(t==2||t==4)return ba}}var mo=k.define(),ho=k.define(),go=k.define(),_o=k.define(),vo=k.define(),yo=k.define(),bo=k.define(),xo=k.define(),So=k.define(),Co=k.define({combine:e=>e.some(e=>e)}),wo=k.define({combine:e=>e.some(e=>e)}),To=k.define(),Eo=class e{constructor(e,t,n,r,i,a=!1){this.range=e,this.y=t,this.x=n,this.yMargin=r,this.xMargin=i,this.isSnapshot=a}map(t){return t.empty?this:new e(this.range.map(t),this.y,this.x,this.yMargin,this.xMargin,this.isSnapshot)}clip(t){return this.range.to<=t.doc.length?this:new e(O.cursor(t.doc.length),this.y,this.x,this.yMargin,this.xMargin,this.isSnapshot)}},es=A.define({map:(e,t)=>e.map(t)}),ts=A.define();function ns(e,t,n){let r=e.facet(_o);r.length?r[0](t):window.onerror&&window.onerror(String(t),n,void 0,void 0,t)||(n?console.error(n+`:`,t):console.error(t))}var rs=k.define({combine:e=>!e.length||e[0]}),is=0,as=k.define({combine(e){return e.filter((t,n)=>{for(let r=0;r<n;r++)if(e[r].plugin==t.plugin)return!1;return!0})}}),os=class e{constructor(e,t,n,r,i){this.id=e,this.create=t,this.domEventHandlers=n,this.domEventObservers=r,this.baseExtensions=i(this),this.extension=this.baseExtensions.concat(as.of({plugin:this,arg:void 0}))}of(e){return this.baseExtensions.concat(as.of({plugin:this,arg:e}))}static define(t,n){let{eventHandlers:r,eventObservers:i,provide:a,decorations:o}=n||{};return new e(is++,t,r,i,e=>{let t=[];return o&&t.push(us.of(t=>{let n=t.plugin(e);return n?o(n):R.none})),a&&t.push(a(e)),t})}static fromClass(t,n){return e.define((e,n)=>new t(e,n),n)}},ss=class{constructor(e){this.spec=e,this.mustUpdate=null,this.value=null}get plugin(){return this.spec&&this.spec.plugin}update(e){if(!this.value){if(this.spec)try{this.value=this.spec.plugin.create(e,this.spec.arg)}catch(t){ns(e.state,t,`CodeMirror plugin crashed`),this.deactivate()}}else if(this.mustUpdate){let e=this.mustUpdate;if(this.mustUpdate=null,this.value.update)try{this.value.update(e)}catch(t){if(ns(e.state,t,`CodeMirror plugin crashed`),this.value.destroy)try{this.value.destroy()}catch{}this.deactivate()}}return this}destroy(e){if(this.value?.destroy)try{this.value.destroy()}catch(t){ns(e.state,t,`CodeMirror plugin crashed`)}}deactivate(){this.spec=this.value=null}},cs=k.define(),ls=k.define(),us=k.define(),ds=k.define(),fs=k.define(),ps=k.define(),ms=k.define();function hs(e,t){let n=e.state.facet(ms);if(!n.length)return n;let r=n.map(t=>t instanceof Function?t(e):t),i=[];return N.spans(r,t.from,t.to,{point(){},span(e,n,r,a){let o=e-t.from,s=n-t.from,c=i;for(let e=r.length-1;e>=0;e--,a--){let t=r[e].spec.bidiIsolate,n;if(a>0&&c.length&&(n=c[c.length-1]).to==o&&n.direction==t)n.to=s,c=n.inner;else{let e={from:o,to:s,direction:t,inner:[]};c.push(e),c=e.inner}}}}),gs(t.text,i)}function gs(e,t){for(let n of t){if(n.direction==null){for(let t=n.from,r=0;t<n.to;r++){let i=r<n.inner.length?n.inner[r]:null,a=po(e,t,i?i.from:n.to);if(a!=null){n.direction=a;break}if(!i)break;t=i.to}n.direction??=B.LTR}gs(e,n.inner)}return t}var _s=k.define(),vs=k.define();function ys(e){let t=[];for(let n of e.state.facet(vs)){let r=n(e);r&&t.push(r)}for(let n of e.state.facet(_s)){let r=n(e);if(r){let{win:n}=e,i=0,a=n.innerWidth,o=0,s=n.innerHeight;if(e.viewState.scrollParent){let t=e.viewState.scrollParent.getBoundingClientRect();i=Math.max(t.left,i),a=Math.min(t.right,a),o=Math.max(t.top,o),s=Math.min(t.bottom,s)}let c={elt:e.dom};r.left!=null&&(c.left=i+r.left),r.right!=null&&(c.right=a-r.right),r.top!=null&&(c.top=o+r.top),r.bottom!=null&&(c.bottom=s-r.bottom),t.push(c)}}return t}var bs=k.define(),xs=class e{constructor(e,t,n,r){this.fromA=e,this.toA=t,this.fromB=n,this.toB=r}join(t){return new e(Math.min(this.fromA,t.fromA),Math.max(this.toA,t.toA),Math.min(this.fromB,t.fromB),Math.max(this.toB,t.toB))}addToSet(e){let t=e.length,n=this;for(;t>0;t--){let r=e[t-1];if(!(r.fromA>n.toA)){if(r.toA<n.fromA)break;n=n.join(r),e.splice(t-1,1)}}return e.splice(t,0,n),e}static extendWithRanges(t,n){if(n.length==0)return t;let r=[];for(let i=0,a=0,o=0;;){let s=i<t.length?t[i].fromB:1e9,c=a<n.length?n[a]:1e9,l=Math.min(s,c);if(l==1e9)break;let u=l+o,d=l,f=u;for(;;)if(a<n.length&&n[a]<=d){let e=n[a+1];a+=2,d=Math.max(d,e);for(let e=i;e<t.length&&t[e].fromB<=d;e++)o=t[e].toA-t[e].toB;f=Math.max(f,e+o)}else if(i<t.length&&t[i].fromB<=d){let e=t[i++];d=Math.max(d,e.toB),f=Math.max(f,e.toA),o=e.toA-e.toB}else break;r.push(new e(u,f,l,d))}return r}},Ss=class e{constructor(e,t,n){this.view=e,this.state=t,this.transactions=n,this.flags=0,this.startState=e.state,this.changes=he.empty(this.startState.doc.length);for(let e of n)this.changes=this.changes.compose(e.changes);let r=[];this.changes.iterChangedRanges((e,t,n,i)=>r.push(new xs(e,t,n,i))),this.changedRanges=r}static create(t,n,r){return new e(t,n,r)}get viewportChanged(){return(this.flags&4)>0}get viewportMoved(){return(this.flags&8)>0}get heightChanged(){return(this.flags&2)>0}get geometryChanged(){return this.docChanged||(this.flags&18)>0}get focusChanged(){return(this.flags&1)>0}get docChanged(){return!this.changes.empty}get selectionSet(){return this.transactions.some(e=>e.selection)}get empty(){return this.flags==0&&this.transactions.length==0}},Cs=[],H=class{constructor(e,t,n=0){this.dom=e,this.length=t,this.flags=n,this.parent=null,e.cmTile=this}get breakAfter(){return this.flags&1}get children(){return Cs}isWidget(){return!1}get isHidden(){return!1}isComposite(){return!1}isLine(){return!1}isText(){return!1}isBlock(){return!1}get domAttrs(){return null}sync(e){if(this.flags|=2,this.flags&4){this.flags&=-5;let e=this.domAttrs;e&&ai(this.dom,e)}}toString(){return this.constructor.name+(this.children.length?`(${this.children})`:``)+(this.breakAfter?`#`:``)}destroy(){this.parent=null}setDOM(e){this.dom=e,e.cmTile=this}get posAtStart(){return this.parent?this.parent.posBefore(this):0}get posAtEnd(){return this.posAtStart+this.length}posBefore(e,t=this.posAtStart){let n=t;for(let t of this.children){if(t==e)return n;n+=t.length+t.breakAfter}throw RangeError(`Invalid child in posBefore`)}posAfter(e){return this.posBefore(e)+e.length}covers(e){return!0}coordsIn(e,t,n){return null}domPosFor(e,t){let n=Si(this.dom),r=this.length?e>0:t>0;return new va(this.parent.dom,n+ +!!r,e==0||e==this.length)}markDirty(e){this.flags&=-3,e&&(this.flags|=4),this.parent&&this.parent.flags&2&&this.parent.markDirty(!1)}get overrideDOMText(){return null}get root(){for(let e=this;e;e=e.parent)if(e instanceof Es)return e;return null}static get(e){return e.cmTile}},ws=class extends H{constructor(e){super(e,0),this._children=[]}isComposite(){return!0}get children(){return this._children}get lastChild(){return this.children.length?this.children[this.children.length-1]:null}append(e){this.children.push(e),e.parent=this}sync(e){if(this.flags&2)return;super.sync(e);let t=this.dom,n=null,r,i=e?.node==t?e:null,a=0;for(let o of this.children){if(o.sync(e),a+=o.length+o.breakAfter,r=n?n.nextSibling:t.firstChild,i&&r!=o.dom&&(i.written=!0),o.dom.parentNode==t)for(;r&&r!=o.dom;)r=Ts(r);else t.insertBefore(o.dom,r);n=o.dom}for(r=n?n.nextSibling:t.firstChild,i&&r&&(i.written=!0);r;)r=Ts(r);this.length=a}};function Ts(e){let t=e.nextSibling;return e.parentNode.removeChild(e),t}var Es=class extends ws{constructor(e,t){super(t),this.view=e}owns(e){for(;e;e=e.parent)if(e==this)return!0;return!1}isBlock(){return!0}nearest(e){for(;;){if(!e)return null;let t=H.get(e);if(t&&this.owns(t))return t;e=e.parentNode}}blockTiles(e){for(let t=[],n=this,r=0,i=0;;)if(r==n.children.length){if(!t.length)return;n=n.parent,n.breakAfter&&i++,r=t.pop()}else{let a=n.children[r++];if(a instanceof ec)t.push(r),n=a,r=0;else{let t=i+a.length,n=e(a,i);if(n!==void 0)return n;i=t+a.breakAfter}}}resolveBlock(e,t){let n,r=-1,i,a=-1;if(this.blockTiles((o,s)=>{let c=s+o.length;if(e>=s&&e<=c){if(o.isWidget()&&t>=-1&&t<=1){if(o.flags&32)return!0;o.flags&16&&(n=void 0)}(s<e||e==c&&(t<-1?o.length:o.covers(1)))&&(!n||!o.isWidget()&&n.isWidget())&&(n=o,r=e-s),(c>e||e==s&&(t>1?o.length:o.covers(-1)))&&(!i||!o.isWidget()&&i.isWidget())&&(i=o,a=e-s)}}),!n&&!i)throw Error(`No tile at position `+e);return n&&t<0||!i?{tile:n,offset:r}:{tile:i,offset:a}}},ec=class e extends ws{constructor(e,t,n){super(e),this.wrapper=t,this._attrs=n?ni(this.wrapper.attributes,{class:`cm-wrapper-partial-top`}):this.wrapper.attributes,this.flags|=4}setPartialBottom(){this._attrs=ni(this._attrs,{class:`cm-wrapper-partial-bottom`})}isBlock(){return!0}covers(e){return this.children.length?e<0?this.children[0].covers(-1):this.lastChild.covers(1):!1}get domAttrs(){return this._attrs}static of(t,n,r){return new e(r||document.createElement(t.tagName),t,n)}},tc=class e extends ws{constructor(e,t){super(e),this.attrs=t}isLine(){return!0}static start(t,n,r){let i=new e(n||document.createElement(`div`),t);return n&&r||(i.flags|=4),i}get domAttrs(){return this.attrs}resolveInline(e,t,n=!1){let r=null,i=-1,a=null,o=-1;function s(e,c){for(let l=0,u=0;l<e.children.length&&u<=c;l++){let d=e.children[l],f=u+d.length;f>=c&&(d.isComposite()?s(d,c-u):(!a||n&&a.isHidden&&(t>0&&!(a.flags&32)||n&&rc(a,d)))&&(f>c||d.flags&32&&t<=1)?(a=d,o=c-u):(u<c||d.flags&16&&!(n&&d.isHidden)&&t>=-1)&&(r=d,i=c-u)),u=f}}s(this,e);let c=(t<0?r:a)||r||a;return c?{tile:c,offset:c==r?i:o}:null}coordsIn(e,t,n){let r=this.resolveInline(e,t,!0);return r?r.tile.coordsIn(Math.max(0,r.offset),t,n):nc(this)}domIn(e,t){let n=this.resolveInline(e,t);if(n){let{tile:e,offset:r}=n;if(this.dom.contains(e.dom))return e.isText()?new va(e.dom,Math.min(e.dom.nodeValue.length,r)):e.domPosFor(r,e.flags&16?1:e.flags&32?-1:t);let i=n.tile.parent,a=!1;for(let e of i.children){if(a)return new va(e.dom,0);e==n.tile&&(a=!0)}}return new va(this.dom,0)}};function nc(e){let t=e.dom.lastChild;if(!t)return e.dom.getBoundingClientRect();let n=bi(t);return n[n.length-1]||null}function rc(e,t){let n=e.coordsIn(0,1),r=t.coordsIn(0,1);return n&&r&&r.top<n.bottom}var ic=class e extends ws{constructor(e,t){super(e),this.mark=t}get domAttrs(){return this.mark.attrs}static of(t,n){let r=new e(n||document.createElement(t.tagName),t);return n||(r.flags|=4),r}},ac=class e extends H{constructor(e,t){super(e,t.length),this.text=t}sync(e){this.flags&2||(super.sync(e),this.dom.nodeValue!=this.text&&(e&&e.node==this.dom&&(e.written=!0),this.dom.nodeValue=this.text))}isText(){return!0}toString(){return JSON.stringify(this.text)}coordsIn(e,t,n){let r=this.dom.nodeValue.length;e>r&&(e=r);let i=e,a=e,o=0;e==0&&t<0||e==r&&t>=0?I.chrome||I.gecko||(e?(i--,o=1):a<r&&(a++,o=-1)):t<0?i--:a<r&&a++;let s=da(this.dom,i,a).getClientRects();if(!s.length)return null;let c=s[(o?o<0:t>=0)?0:s.length-1];return I.safari&&!o&&c.width==0&&(c=Array.prototype.find.call(s,e=>e.width)||c),n==null?c:Ei(c,(o?o>0:t<0)==n)}static of(t,n){let r=new e(n||document.createTextNode(t),t);return n||(r.flags|=2),r}},oc=class e extends H{constructor(e,t,n,r){super(e,t,r),this.widget=n}isWidget(){return!0}get isHidden(){return this.widget.isHidden}covers(e){return this.flags&48?!1:(this.flags&(e<0?64:128))>0}coordsIn(e,t){return this.coordsInWidget(e,t,!1)}coordsInWidget(e,t,n){let r=this.widget.coordsAt(this.dom,e,t);if(r)return r;if(n)return Ei(this.dom.getBoundingClientRect(),this.length?e==0:t<=0);{let t=this.dom.getClientRects(),n=null;if(!t.length)return null;let r=this.flags&16?!0:this.flags&32?!1:e>0;for(let i=r?t.length-1:0;n=t[i],!(e>0?i==0:i==t.length-1||n.top<n.bottom);i+=r?-1:1);return Ei(n,!r)}}get overrideDOMText(){if(!this.length)return w.empty;let{root:e}=this;if(!e)return w.empty;let t=this.posAtStart;return e.view.state.doc.slice(t,t+this.length)}destroy(){super.destroy(),this.widget.destroy(this.dom)}static of(t,n,r,i,a){return a||(a=t.toDOM(n),t.editable||(a.contentEditable=`false`)),new e(a,r,t,i)}},sc=class extends H{constructor(e){let t=document.createElement(`img`);t.className=`cm-widgetBuffer`,t.setAttribute(`aria-hidden`,`true`),super(t,0,e)}get isHidden(){return!0}get overrideDOMText(){return w.empty}coordsIn(e,t,n){let r=this.dom.getBoundingClientRect();return n==null?r:Ei(r,t>0==n)}},cc=class{constructor(e){this.index=0,this.beforeBreak=!1,this.parents=[],this.tile=e}advance(e,t,n){let{tile:r,index:i,beforeBreak:a,parents:o}=this;for(;e||t>0;)if(!r.isComposite()){let t=r.length;if(i<t&&e){let a=Math.min(e,t-i);n&&n.skip(r,i,i+a),e-=a,i+=a}if(i==t)a=!!r.breakAfter,{tile:r,index:i}=o.pop(),i++;else if(!e)break}else if(a){if(!e)break;n&&n.break(),e--,a=!1}else if(i==r.children.length){if(!e&&!o.length)break;n&&n.leave(r),a=!!r.breakAfter,{tile:r,index:i}=o.pop(),i++}else{let s=r.children[i],c=s.breakAfter;(t>0?s.length<=e:s.length<e)&&(!n||n.skip(s,0,s.length)!==!1||!s.isComposite)?(a=!!c,i++,e-=s.length):(o.push({tile:r,index:i}),r=s,i=0,n&&s.isComposite()&&n.enter(s))}return this.tile=r,this.index=i,this.beforeBreak=a,this}get root(){return this.parents.length?this.parents[0].tile:this.tile}},lc=class{constructor(e,t,n,r){this.from=e,this.to=t,this.wrapper=n,this.rank=r}},uc=class{constructor(e,t){this.tile=e,this.to=t}},dc=class{constructor(e,t,n){this.cache=e,this.root=t,this.blockWrappers=n,this.curLine=null,this.lastBlock=null,this.afterWidget=null,this.pos=0,this.activeWrappers=[],this.wrapperPos=0,this.openWrappers=[],this.lastGapEnd=0}addText(e,t,n,r){this.flushBuffer();let i=this.ensureMarks(t,n),a=i.lastChild;if(a&&a.isText()&&!(a.flags&8)&&a.length+e.length<512){this.cache.reused.set(a,2);let t=i.children[i.children.length-1]=new ac(a.dom,a.text+e);t.parent=i}else i.append(r||ac.of(e,this.cache.find(ac)?.dom));this.pos+=e.length,this.afterWidget=null}addComposition(e,t){let n=this.curLine;n.dom!=t.line.dom&&(n.setDOM(this.cache.reused.has(t.line)?xc(t.line.dom):t.line.dom),this.cache.reused.set(t.line,2));let r=n;for(let e=t.marks.length-1;e>=0;e--){let n=t.marks[e],i=r.lastChild;if(i instanceof ic&&i.mark.eq(n.mark))i.dom!=n.dom&&i.setDOM(xc(n.dom)),r=i;else{let{dom:e}=n;this.cache.reused.get(n)&&H.get(n.dom)&&(e=xc(n.dom));let t=ic.of(n.mark,e);r.append(t),r=t}this.cache.reused.set(n,2)}let i=H.get(e.text);i&&this.cache.reused.set(i,2);let a=new ac(e.text,e.text.nodeValue);a.flags|=8,this.pos=e.range.toB,r.append(a)}addInlineWidget(e,t,n){let r=this.afterWidget&&e.flags&48&&(this.afterWidget.flags&48)==(e.flags&48);r||this.flushBuffer();let i=this.ensureMarks(t,n);!r&&!(e.flags&16)&&i.append(this.getBuffer(1)),i.append(e),this.pos+=e.length,this.afterWidget=e}addMark(e,t,n){this.flushBuffer(),this.ensureMarks(t,n).append(e),this.pos+=e.length,this.afterWidget=null}addBlockWidget(e){if(e.widget instanceof wc){for(;this.openWrappers.length;)this.openWrappers.pop().tile.setPartialBottom();this.root.append(e),this.lastGapEnd=this.pos}else this.getBlockPos().append(e);this.pos+=e.length,this.lastBlock=e,this.endLine()}continueWidget(e){let t=this.afterWidget||this.lastBlock;t.length+=e,this.pos+=e}addLineStart(e,t){e||=vc;let n=tc.start(e,t||this.cache.find(tc)?.dom,!!t);this.getBlockPos().append(this.lastBlock=this.curLine=n)}addLine(e){this.getBlockPos().append(e),this.pos+=e.length,this.lastBlock=e,this.endLine()}addBreak(){this.lastBlock.flags|=1,this.endLine(),this.pos++}addLineStartIfNotCovered(e){this.blockPosCovered()||this.addLineStart(e)}ensureLine(e){this.curLine||this.addLineStart(e)}ensureMarks(e,t){let n=this.curLine;for(let r=e.length-1;r>=0;r--){let i=e[r],a;if(t>0&&(a=n.lastChild)&&a instanceof ic&&a.mark.eq(i))n=a,t--;else{let e=ic.of(i,this.cache.find(ic,e=>e.mark.eq(i))?.dom);n.append(e),n=e,t=0}}return n}endLine(){if(this.curLine){this.flushBuffer();let e=this.curLine.lastChild;(!e||!gc(this.curLine,!1)||e.dom.nodeName!=`BR`&&e.isWidget()&&!(I.ios&&gc(this.curLine,!0)))&&this.curLine.append(this.cache.findWidget(Cc,0,32)||new oc(Cc.toDOM(),0,Cc,32)),this.curLine=this.afterWidget=null}}updateActiveWrappers(){let e=this.activeWrappers;this.wrapperPos>this.pos+1e4&&(this.blockWrappers.goto(this.pos),e.length=0);for(let t=e.length-1;t>=0;t--)e[t].to<this.pos&&e.splice(t,1);for(let t=this.blockWrappers;t.value&&t.from<=this.pos;t.next())if(t.to>=this.pos){let n=t.rank*102+t.value.rank,r=new lc(t.from,t.to,t.value,n),i=e.length;for(;i>0&&(e[i-1].rank-r.rank||e[i-1].to-r.to)<0;)i--;e.splice(i,0,r)}this.wrapperPos=this.pos}updateOpenWrappers(){for(;this.openWrappers.length>this.activeWrappers.length;)this.openWrappers.pop();let e=this.root;for(let t=0,n=!0;t<this.activeWrappers.length;t++){let r=this.activeWrappers[t],i=n&&t<this.openWrappers.length?this.openWrappers[t]:null;if(i&&i.to>=this.pos&&i.tile.wrapper.eq(r.wrapper))e=this.openWrappers[t].tile;else{let i=this.cache.find(ec,e=>e.wrapper.eq(r.wrapper)),a=ec.of(r.wrapper,r.from<this.lastGapEnd,i?.dom);this.openWrappers[t]=new uc(a,r.to),e.append(a),e=a,n=!1}}return e}getBlockPos(){return this.updateActiveWrappers(),this.updateOpenWrappers()}blockPosCovered(){let e=this.lastBlock;return e!=null&&!e.breakAfter&&(!e.isWidget()||(e.flags&160)>0)}getBuffer(e){let t=2|(e<0?16:32),n=this.cache.find(sc,void 0,1);return n&&(n.flags=t),n||new sc(t)}flushBuffer(){this.afterWidget&&!(this.afterWidget.flags&32)&&(this.afterWidget.parent.append(this.getBuffer(-1)),this.afterWidget=null)}},fc=class{constructor(e){this.skipCount=0,this.text=``,this.textOff=0,this.cursor=e.iter()}skip(e){this.textOff+e<=this.text.length?this.textOff+=e:(this.skipCount+=e-(this.text.length-this.textOff),this.text=``,this.textOff=0)}next(e){if(this.textOff==this.text.length){let{value:t,lineBreak:n,done:r}=this.cursor.next(this.skipCount);if(this.skipCount=0,r)throw Error(`Ran out of text content when drawing inline views`);this.text=t;let i=this.textOff=Math.min(e,t.length);return n?null:t.slice(0,i)}let t=Math.min(this.text.length,this.textOff+e),n=this.text.slice(this.textOff,t);return this.textOff=t,n}},pc=[oc,tc,ac,ic,sc,ec,Es];for(let e=0;e<pc.length;e++)pc[e].bucket=e;var mc=class{constructor(e){this.view=e,this.buckets=pc.map(()=>[]),this.index=pc.map(()=>0),this.reused=new Map,this.dir=1}add(e){let t=e.constructor.bucket,n=this.buckets[t];n.length<6?n.push(e):n[this.index[t]=(this.index[t]+1)%6]=e}find(e,t,n=2){let r=e.bucket,i=this.buckets[r],a=this.index[r],[o,s,c]=this.dir>0?[0,i.length,1]:[i.length-1,-1,-1];for(let e=o;e!=s;e+=c){let o=(e+a)%i.length,s=i[o];if((!t||t(s))&&!this.reused.has(s))return i.splice(o,1),o<a&&this.index[r]--,this.reused.set(s,n),s}return null}findWidget(e,t,n){let r=this.buckets[0];if(r.length)for(let i=0,a=0;;i++){if(i==r.length){if(a)return null;a=1,i=0}let o=r[i];if(!this.reused.has(o)&&(a==0?o.widget.compare(e):o.widget.constructor==e.constructor&&e.updateDOM(o.dom,this.view,o.widget)))return r.splice(i,1),i<this.index[0]&&this.index[0]--,o.widget==e&&o.length==t&&(o.flags&497)==n?(this.reused.set(o,1),o):(this.reused.set(o,2),new oc(o.dom,t,e,o.flags&-498|n))}}reuse(e){return this.reused.set(e,1),e}maybeReuse(e,t=2){if(!this.reused.has(e))return this.reused.set(e,t),e.dom}clear(){for(let e=0;e<this.buckets.length;e++)this.buckets[e].length=this.index[e]=0}},hc=class{constructor(e,t,n,r,i){this.view=e,this.decorations=r,this.disallowBlockEffectsFor=i,this.openWidget=!1,this.openMarks=0,this.cache=new mc(e),this.text=new fc(e.state.doc),this.builder=new dc(this.cache,new Es(e,e.contentDOM),N.iter(n)),this.cache.reused.set(t,2),this.old=new cc(t),this.reuseWalker={skip:(e,t,n)=>{if(this.cache.add(e),e.isComposite())return!1},enter:e=>this.cache.add(e),leave:()=>{},break:()=>{}}}run(e,t){let n=t&&this.getCompositionContext(t.text);for(let r=0,i=0,a=0;;){let o=a<e.length?e[a++]:null,s=o?o.fromA:this.old.root.length;if(s>r){let e=s-r;this.cache.dir=-1,this.preserve(e,!a,!o),this.cache.dir=1,r=s,i+=e}if(!o)break;t&&o.fromA<=t.range.fromA&&o.toA>=t.range.toA?(this.forward(o.fromA,t.range.fromA,t.range.fromA<t.range.toA?1:-1),this.emit(i,t.range.fromB),this.builder.flushBuffer(),this.cache.clear(),this.builder.addComposition(t,n),this.text.skip(t.range.toB-t.range.fromB),this.forward(t.range.fromA,o.toA),this.emit(t.range.toB,o.toB)):(this.forward(o.fromA,o.toA),this.emit(i,o.toB)),i=o.toB,r=o.toA}return this.builder.curLine&&this.builder.endLine(),this.builder.root}preserve(e,t,n){let r=bc(this.old),i=this.openMarks;this.old.advance(e,n?1:-1,{skip:(e,t,n)=>{if(e.isWidget()){if(this.openWidget)this.builder.continueWidget(n-t);else{let a=n>0||t<e.length?oc.of(e.widget,this.view,n-t,e.flags&496,this.cache.maybeReuse(e)):this.cache.reuse(e);a.flags&256?(a.flags&=-2,this.builder.addBlockWidget(a)):(this.builder.ensureLine(null),this.builder.addInlineWidget(a,r,i),i=r.length)}}else if(e.isText())this.builder.ensureLine(null),!t&&n==e.length&&!this.cache.reused.has(e)?this.builder.addText(e.text,r,i,this.cache.reuse(e)):(this.cache.add(e),this.builder.addText(e.text.slice(t,n),r,i)),i=r.length;else if(e.isLine())e.flags&=-2,this.cache.reused.set(e,1),this.builder.addLine(e);else if(e instanceof sc)this.cache.add(e);else if(e instanceof ic)this.builder.ensureLine(null),this.builder.addMark(e,r,i),this.cache.reused.set(e,1),i=r.length;else return!1;this.openWidget=!1},enter:e=>{e.isLine()?this.builder.addLineStart(e.attrs,this.cache.maybeReuse(e)):(this.cache.add(e),e instanceof ic&&r.unshift(e.mark)),this.openWidget=!1},leave:e=>{e.isLine()?r.length&&=i=0:e instanceof ic&&(r.shift(),i=Math.min(i,r.length))},break:()=>{this.builder.addBreak(),this.openWidget=!1}}),this.text.skip(e)}emit(e,t){let n=null,r=this.builder,i=-1,a=N.spans(this.decorations,e,t,{point:(e,t,a,o,s,c)=>{if(a instanceof di){if(this.disallowBlockEffectsFor[c]){if(a.block)throw RangeError(`Block decorations may not be specified via plugins`);if(t>this.view.state.doc.lineAt(e).to)throw RangeError(`Decorations that replace line breaks may not be specified via plugins`)}if(i=o.length,s>o.length)r.continueWidget(t-e);else{let i=a.widget||(a.block?Sc.block:Sc.inline),c=_c(a),l=this.cache.findWidget(i,t-e,c)||oc.of(i,this.view,t-e,c);a.block?(a.startSide>0&&r.addLineStartIfNotCovered(n),r.addBlockWidget(l)):(r.ensureLine(n),r.addInlineWidget(l,o,s))}n=null}else n=yc(n,a);t>e&&this.text.skip(t-e)},span:(e,t,a,o)=>{for(let i=e;i<t;){let s=this.text.next(Math.min(512,t-i));s==null?(r.addLineStartIfNotCovered(n),r.addBreak(),i++):(r.ensureLine(n),r.addText(s,a,i==e?o:a.length),i+=s.length),n=null}i=a.length}});i>-1&&(this.openWidget=a>i),this.openWidget||r.addLineStartIfNotCovered(n),this.openMarks=a}forward(e,t,n=1){t-e<=10?this.old.advance(t-e,n,this.reuseWalker):(this.old.advance(5,-1,this.reuseWalker),this.old.advance(t-e-10,-1),this.old.advance(5,n,this.reuseWalker))}getCompositionContext(e){let t=[],n=null;for(let r=e.parentNode;;r=r.parentNode){let e=H.get(r);if(r==this.view.contentDOM)break;e instanceof ic?t.push(e):e?.isLine()?n=e:e instanceof ec||(r.nodeName==`DIV`&&!n?n=new tc(r,vc):n||t.push(ic.of(new li({tagName:r.nodeName.toLowerCase(),attributes:si(r)}),r)))}return n?{line:n,marks:t}:null}};function gc(e,t){let n=e=>{for(let r of e.children)if((t?r.isText():r.length)||n(r))return!0;return!1};return n(e)}function _c(e){let t=e.isReplace?(e.startSide<0?64:0)|(e.endSide>0?128:0):e.startSide>0?32:16;return e.block&&(t|=256),t}var vc={class:`cm-line`};function yc(e,t){let n=t.spec.attributes,r=t.spec.class;return!n&&!r||(e||={class:`cm-line`},n&&ni(n,e),r&&(e.class+=` `+r)),e}function bc(e){let t=[];for(let n=e.parents.length;n>1;n--){let r=n==e.parents.length?e.tile:e.parents[n].tile;r instanceof ic&&t.push(r.mark)}return t}function xc(e){let t=H.get(e);return t&&t.setDOM(e.cloneNode()),e}var Sc=class extends ci{constructor(e){super(),this.tag=e}eq(e){return e.tag==this.tag}toDOM(){return document.createElement(this.tag)}updateDOM(e){return e.nodeName.toLowerCase()==this.tag}get isHidden(){return!0}};Sc.inline=new Sc(`span`),Sc.block=new Sc(`div`);var Cc=new class extends ci{toDOM(){return document.createElement(`br`)}get isHidden(){return!0}get editable(){return!0}},wc=class extends ci{constructor(e){super(),this.height=e}toDOM(){let e=document.createElement(`div`);return e.className=`cm-gap`,this.updateDOM(e),e}eq(e){return e.height==this.height}updateDOM(e){return e.style.height=this.height+`px`,!0}get editable(){return!0}get estimatedHeight(){return this.height}ignoreEvent(){return!1}},Tc=class{constructor(e){this.view=e,this.decorations=[],this.blockWrappers=[],this.dynamicDecorationMap=[!1],this.domChanged=null,this.hasComposition=null,this.editContextFormatting=R.none,this.lastCompositionAfterCursor=!1,this.minWidth=0,this.minWidthFrom=0,this.minWidthTo=0,this.impreciseAnchor=null,this.impreciseHead=null,this.forceSelection=!1,this.lastUpdate=Date.now(),this.updateDeco(),this.tile=new Es(e,e.contentDOM),this.updateInner([new xs(0,0,0,e.state.doc.length)],null)}update(e){let t=e.changedRanges;this.minWidth>0&&t.length&&(t.every(({fromA:e,toA:t})=>t<this.minWidthFrom||e>this.minWidthTo)?(this.minWidthFrom=e.changes.mapPos(this.minWidthFrom,1),this.minWidthTo=e.changes.mapPos(this.minWidthTo,1)):this.minWidth=this.minWidthFrom=this.minWidthTo=0),this.updateEditContextFormatting(e);let n=-1;this.view.inputState.composing>=0&&!this.view.observer.editContext&&(this.domChanged?.newSel?n=this.domChanged.newSel.head:!ll(e.changes,this.hasComposition)&&!e.selectionSet&&(n=e.state.selection.main.head));let r=n>-1?nl(this.view,e.changes,n):null;if(this.domChanged=null,this.hasComposition){let{from:n,to:r}=this.hasComposition;t=new xs(n,r,e.changes.mapPos(n,-1),e.changes.mapPos(r,1)).addToSet(t.slice())}this.hasComposition=r?{from:r.range.fromB,to:r.range.toB}:null,(I.ie||I.chrome)&&!r&&e&&e.state.doc.lines!=e.startState.doc.lines&&(this.forceSelection=!0);let i=this.decorations,a=this.blockWrappers;this.updateDeco();let o=al(i,this.decorations,e.changes);o.length&&(t=xs.extendWithRanges(t,o));let s=sl(a,this.blockWrappers,e.changes);return s.length&&(t=xs.extendWithRanges(t,s)),r&&!t.some(e=>e.fromA<=r.range.fromA&&e.toA>=r.range.toA)&&(t=r.range.addToSet(t.slice())),this.tile.flags&2&&t.length==0?!1:(this.updateInner(t,r),e.transactions.length&&(this.lastUpdate=Date.now()),!0)}updateInner(e,t){this.view.viewState.setMustMeasure();let{observer:n}=this.view;n.ignore(()=>{if(t||e.length){let n=this.tile,r=new hc(this.view,n,this.blockWrappers,this.decorations,this.dynamicDecorationMap);t&&H.get(t.text)&&r.cache.reused.set(H.get(t.text),2),this.tile=r.run(e,t),Ec(n,r.cache.reused)}this.tile.dom.style.height=this.view.viewState.contentHeight/this.view.scaleY+`px`,this.tile.dom.style.flexBasis=this.minWidth?this.minWidth+`px`:``;let r=I.chrome||I.ios?{node:n.selectionRange.focusNode,written:!1}:void 0;this.tile.sync(r),r&&(r.written||n.selectionRange.focusNode!=r.node||!this.tile.dom.contains(r.node))&&(this.forceSelection=!0),this.tile.dom.style.height=``});let r=[];if(this.view.viewport.from||this.view.viewport.to<this.view.state.doc.length)for(let e of this.tile.children)e.isWidget()&&e.widget instanceof wc&&r.push(e.dom);n.updateGaps(r)}updateEditContextFormatting(e){this.editContextFormatting=this.editContextFormatting.map(e.changes);for(let t of e.transactions)for(let e of t.effects)e.is(ts)&&(this.editContextFormatting=e.value)}updateSelection(e=!1,t=!1){let{view:n}=this,r=n.state.selection.main;(e||!n.observer.selectionRange.focusNode)&&n.observer.readSelectionRange();let{dom:i}=this.tile,a=n.root.activeElement,o=a==i,s=!o&&!(n.state.facet(rs)||i.tabIndex>-1)&&yi(i,n.observer.selectionRange)&&!(a&&i.contains(a));if(!(o||t||s))return;if(n.inputState.androidSelection>-1){n.inputState.androidSelectionNeedsFlush=!0;return}let c=this.forceSelection;this.forceSelection=!1;let l,u;if(r.empty?u=l=this.inlineDOMNearPos(r.anchor,r.assoc||1):(u=this.inlineDOMNearPos(r.head,r.head==r.from?1:-1),l=this.inlineDOMNearPos(r.anchor,r.anchor==r.from?1:-1)),I.gecko&&r.empty&&!this.hasComposition&&el(l)){let e=document.createTextNode(``);n.observer.ignore(()=>l.node.insertBefore(e,l.node.childNodes[l.offset]||null)),l=u=new va(e,0),c=!0}let d=n.observer.selectionRange;!c&&d.focusNode&&(xi(l.node,l.offset,d.anchorNode,d.anchorOffset)&&xi(u.node,u.offset,d.focusNode,d.focusOffset)||this.suppressWidgetCursorChange(d,r))||(n.observer.ignore(()=>{I.android&&I.chrome&&i.contains(d.focusNode)&&cl(d.focusNode,i)&&(i.blur(),i.focus({preventScroll:!0}));let e=_i(n.root);if(e){if(r.empty){if(I.gecko){let e=rl(l.node,l.offset);if(e&&e!=3){let t=(e==1?ga:_a)(l.node,l.offset);t&&(l=new va(t.node,t.offset))}}e.collapse(l.node,l.offset),r.bidiLevel!=null&&e.caretBidiLevel!==void 0&&(e.caretBidiLevel=r.bidiLevel)}else if(e.extend){e.collapse(l.node,l.offset);try{e.extend(u.node,u.offset)}catch{}}else{let t=document.createRange();r.anchor>r.head&&([l,u]=[u,l]),t.setEnd(u.node,u.offset),t.setStart(l.node,l.offset),e.removeAllRanges(),e.addRange(t)}}s&&n.root.activeElement==i&&(i.blur(),a&&a.focus())}),n.observer.setSelectionRange(l,u)),this.impreciseAnchor=l.precise?null:new va(d.anchorNode,d.anchorOffset),this.impreciseHead=u.precise?null:new va(d.focusNode,d.focusOffset)}suppressWidgetCursorChange(e,t){return this.hasComposition&&t.empty&&xi(e.focusNode,e.focusOffset,e.anchorNode,e.anchorOffset)&&this.posFromDOM(e.focusNode,e.focusOffset)==t.head}enforceCursorAssoc(){if(this.hasComposition)return;let{view:e}=this,t=e.state.selection.main,n=_i(e.root),{anchorNode:r,anchorOffset:i}=e.observer.selectionRange;if(!n||!t.empty||!t.assoc||!n.modify)return;let a=this.lineAt(t.head,t.assoc);if(!a)return;let o=a.posAtStart;if(t.head==o||t.head==o+a.length)return;let s=this.coordsAt(t.head,-1),c=this.coordsAt(t.head,1);if(!s||!c||s.bottom>c.top)return;let l=this.domAtPos(t.head+t.assoc,t.assoc);n.collapse(l.node,l.offset),n.modify(`move`,t.assoc<0?`forward`:`backward`,`lineboundary`),e.observer.readSelectionRange();let u=e.observer.selectionRange;e.docView.posFromDOM(u.anchorNode,u.anchorOffset)!=t.from&&n.collapse(r,i)}posFromDOM(e,t){let n=this.tile.nearest(e);if(!n)return this.tile.dom.compareDocumentPosition(e)&2?0:this.view.state.doc.length;let r=n.posAtStart;if(n.isComposite()){let i;if(e==n.dom)i=n.dom.childNodes[t];else{let r=Ti(e)==0?0:t==0?-1:1;for(;;){let t=e.parentNode;if(t==n.dom)break;r==0&&t.firstChild!=t.lastChild&&(r=e==t.firstChild?-1:1),e=t}i=r<0?e:e.nextSibling}if(i==n.dom.firstChild)return r;for(;i&&!H.get(i);)i=i.nextSibling;if(!i)return r+n.length;for(let e=0,t=r;;e++){let r=n.children[e];if(r.dom==i)return t;t+=r.length+r.breakAfter}}else if(n.isText())return e==n.dom?r+t:r+(t?n.length:0);else return r}domAtPos(e,t){let{tile:n,offset:r}=this.tile.resolveBlock(e,t);return n.isWidget()?n.domPosFor(r,t):n.domIn(r,t)}inlineDOMNearPos(e,t){let n,r=-1,i=!1,a,o=-1,s=!1;return this.tile.blockTiles((t,c)=>{if(t.isWidget()){if(t.flags&32&&c>=e)return!0;t.flags&16&&(i=!0)}else{let l=c+t.length;if(c<=e&&(n=t,r=e-c,i=l<e),l>=e&&!a&&(a=t,o=e-c,s=c>e),c>e&&a)return!0}}),!n&&!a?this.domAtPos(e,t):(i&&a?n=null:s&&n&&(a=null),n&&t<0||!a?n.domIn(r,t):a.domIn(o,t))}coordsAt(e,t,n){let{tile:r,offset:i}=this.tile.resolveBlock(e,t);return r.isWidget()?r.widget instanceof wc?null:r.coordsInWidget(i,t,!0):r.coordsIn(i,t,n)}lineAt(e,t){let{tile:n}=this.tile.resolveBlock(e,t);return n.isLine()?n:null}coordsForChar(e){let{tile:t,offset:n}=this.tile.resolveBlock(e,1);if(!t.isLine())return null;function r(e,t){if(e.isComposite())for(let n of e.children){if(n.length>=t){let e=r(n,t);if(e)return e}if((t-=n.length)<0)break}else if(e.isText()&&t<e.length){let n=E(e.text,t);if(n==t)return null;let r=da(e.dom,t,n).getClientRects();for(let e=0;e<r.length;e++){let t=r[e];if(e==r.length-1||t.top<t.bottom&&t.left<t.right)return t}}return null}return r(t,n)}measureVisibleLineHeights(e){let t=[],{from:n,to:r}=e,i=this.view.contentDOM.clientWidth,a=i>Math.max(this.view.scrollDOM.clientWidth,this.minWidth)+1,o=-1,s=this.view.textDirection==B.LTR,c=0,l=(e,u,d)=>{for(let f=0;f<e.children.length&&!(u>r);f++){let r=e.children[f],p=u+r.length,m=r.dom.getBoundingClientRect(),{height:h}=m;if(d&&!f&&(c+=m.top-d.top),r instanceof ec)p>n&&l(r,u,m);else if(u>=n&&(c>0&&t.push(-c),t.push(h+c),c=0,a)){let e=r.dom.lastChild,t=e?bi(e):[];if(t.length){let e=t[t.length-1],n=s?e.right-m.left:m.right-e.left;n>o&&(o=n,this.minWidth=i,this.minWidthFrom=u,this.minWidthTo=p)}}d&&f==e.children.length-1&&(c+=d.bottom-m.bottom),u=p+r.breakAfter}};return l(this.tile,0,null),t}textDirectionAt(e){let{tile:t}=this.tile.resolveBlock(e,1);return getComputedStyle(t.dom).direction==`rtl`?B.RTL:B.LTR}measureTextSize(){let e=this.tile.blockTiles(e=>{if(e.isLine()&&e.children.length&&e.length<=20){let t=0,n;for(let r of e.children){if(!r.isText()||/[^ -~]/.test(r.text))return;let e=bi(r.dom);if(e.length!=1)return;t+=e[0].width,n=e[0].height}if(t)return{lineHeight:e.dom.getBoundingClientRect().height,charWidth:t/e.length,textHeight:n}}});if(e)return e;let t=document.createElement(`div`),n,r,i;return t.className=`cm-line`,t.style.width=`99999px`,t.style.position=`absolute`,t.textContent=`abc def ghi jkl mno pqr stu`,this.view.observer.ignore(()=>{this.tile.dom.appendChild(t);let e=bi(t.firstChild)[0];n=t.getBoundingClientRect().height,r=e&&e.width?e.width/27:7,i=e&&e.height?e.height:n,t.remove()}),{lineHeight:n,charWidth:r,textHeight:i}}computeBlockGapDeco(){let e=[],t=this.view.viewState;for(let n=0,r=0;;r++){let i=r==t.viewports.length?null:t.viewports[r],a=i?i.from-1:this.view.state.doc.length;if(a>n){let r=(t.lineBlockAt(a).bottom-t.lineBlockAt(n).top)/this.view.scaleY;e.push(R.replace({widget:new wc(r),block:!0,inclusive:!0,isBlockGap:!0}).range(n,a))}if(!i)break;n=i.to+1}return R.set(e)}updateDeco(){let e=1,t=this.view.state.facet(us).map(t=>(this.dynamicDecorationMap[e++]=typeof t==`function`)?t(this.view):t),n=!1,r=this.view.state.facet(fs).map((e,t)=>{let r=typeof e==`function`;return r&&(n=!0),r?e(this.view):e});for(r.length&&(this.dynamicDecorationMap[e++]=n,t.push(N.join(r))),this.decorations=[this.editContextFormatting,...t,this.computeBlockGapDeco(),this.view.viewState.lineGapDeco];e<this.decorations.length;)this.dynamicDecorationMap[e++]=!1;this.blockWrappers=this.view.state.facet(ds).map(e=>typeof e==`function`?e(this.view):e)}scrollIntoView(e){if(e.isSnapshot){let t=this.view.viewState.lineBlockAt(e.range.head);this.view.scrollDOM.scrollTop=t.top-e.yMargin,this.view.scrollDOM.scrollLeft=e.xMargin;return}for(let t of this.view.state.facet(To))try{if(t(this.view,e.range,e))return!0}catch(e){ns(this.view.state,e,`scroll handler`)}let{range:t}=e,n=this.coordsAt(t.head,t.assoc||(t.head>t.anchor?-1:1)),r;if(!n)return;!t.empty&&(r=this.coordsAt(t.anchor,t.anchor>t.head?-1:1))&&(n={left:Math.min(n.left,r.left),top:Math.min(n.top,r.top),right:Math.max(n.right,r.right),bottom:Math.max(n.bottom,r.bottom)});let{offsetWidth:i,offsetHeight:a}=this.view.scrollDOM;if(ra(this.view.scrollDOM,n,ys(this.view),t.head<t.anchor?-1:1,e.x,e.y,Math.max(Math.min(e.xMargin,i),-i),Math.max(Math.min(e.yMargin,a),-a),this.view.textDirection==B.LTR),window.visualViewport&&window.innerHeight-window.visualViewport.height>1&&(n.top>window.visualViewport.offsetTop+window.visualViewport.height||n.bottom<window.visualViewport.offsetTop)){let e=this.view.docView.lineAt(t.head,1);if(e){let t=oa(e.dom);e.dom.scrollIntoView({block:`nearest`}),sa(t,!1)}}}lineHasWidget(e){let t=e=>e.isWidget()||e.children.some(t);return t(this.tile.resolveBlock(e,1).tile)}destroy(){Ec(this.tile)}};function Ec(e,t){let n=t?.get(e);if(n!=1){n??e.destroy();for(let n of e.children)Ec(n,t)}}function el(e){return z(e.node)&&e.node.firstChild&&(e.offset==0||e.node.childNodes[e.offset-1].contentEditable==`false`)&&(e.offset==e.node.childNodes.length||e.node.childNodes[e.offset].contentEditable==`false`)}function tl(e,t){let n=e.observer.selectionRange;if(!n.focusNode)return null;let r=ga(n.focusNode,n.focusOffset),i=_a(n.focusNode,n.focusOffset),a=r||i;if(i&&r&&i.node!=r.node){let t=H.get(i.node);if(!t||t.isText()&&t.text!=i.node.nodeValue)a=i;else if(e.docView.lastCompositionAfterCursor){let e=H.get(r.node);!e||e.isText()&&e.text!=r.node.nodeValue||(a=i)}}if(e.docView.lastCompositionAfterCursor=a!=r,!a)return null;let o=t-a.offset;return{from:o,to:o+a.node.nodeValue.length,node:a.node}}function nl(e,t,n){let r=tl(e,n);if(!r)return null;let{node:i,from:a,to:o}=r,s=i.nodeValue;if(/[\n\r]/.test(s)||e.state.doc.sliceString(r.from,r.to)!=s)return null;let c=t.invertedDesc;return{range:new xs(c.mapPos(a),c.mapPos(o),a,o),text:i}}function rl(e,t){return z(e)?(t&&e.childNodes[t-1].contentEditable==`false`?1:0)|(t<e.childNodes.length&&e.childNodes[t].contentEditable==`false`?2:0):0}var il=class{constructor(){this.changes=[]}compareRange(e,t){mi(e,t,this.changes)}comparePoint(e,t){mi(e,t,this.changes)}boundChange(e){mi(e,e,this.changes)}};function al(e,t,n){let r=new il;return N.compare(e,t,n,r),r.changes}var ol=class{constructor(){this.changes=[]}compareRange(e,t){mi(e,t,this.changes)}comparePoint(){}boundChange(e){mi(e,e,this.changes)}};function sl(e,t,n){let r=new ol;return N.compare(e,t,n,r),r.changes}function cl(e,t){for(let n=e;n&&n!=t;n=n.assignedSlot||n.parentNode)if(z(n)&&n.contentEditable==`false`)return!0;return!1}function ll(e,t){let n=!1;return t&&e.iterChangedRanges((e,r)=>{e<t.to&&r>t.from&&(n=!0)}),n}function ul(e,t,n=1){let r=e.charCategorizer(t),i=e.doc.lineAt(t),a=t-i.from;if(i.length==0)return O.cursor(t);a==0?n=1:a==i.length&&(n=-1);let o=a,s=a;n<0?o=E(i.text,a,!1):s=E(i.text,a);let c=r(i.text.slice(o,s));for(;o>0;){let e=E(i.text,o,!1);if(r(i.text.slice(e,o))!=c)break;o=e}for(;s<i.length;){let e=E(i.text,s);if(r(i.text.slice(s,e))!=c)break;s=e}return O.undirectionalRange(o+i.from,s+i.from)}function dl(e,t,n,r,i){let a=Math.round((r-t.left)*e.defaultCharacterWidth);if(e.lineWrapping&&n.height>e.defaultLineHeight*1.5){let t=e.viewState.heightOracle.textHeight,r=Math.floor((i-n.top-(e.defaultLineHeight-t)*.5)/t);a+=r*e.viewState.heightOracle.lineLength}let o=e.state.sliceDoc(n.from,n.to);return n.from+ir(o,a,e.state.tabSize)}function fl(e,t,n){let r=e.lineBlockAt(t);if(Array.isArray(r.type)){let e;for(let i of r.type){if(i.from>t)break;if(!(i.to<t)){if(i.from<t&&i.to>t)return i;(!e||i.type==L.Text&&(e.type!=i.type||(n<0?i.from<t:i.to>t)))&&(e=i)}}return e||r}return r}function pl(e,t,n,r){let i=fl(e,t.head,t.assoc||-1),a=!r||i.type!=L.Text||!(e.lineWrapping||i.widgetLineBreaks)?null:e.coordsAtPos(t.assoc<0&&t.head>i.from?t.head-1:t.head);if(a){let t=e.dom.getBoundingClientRect(),r=e.textDirectionAt(i.from),o=e.posAndSideAtCoords({x:n==(r==B.LTR)?t.right-1:t.left+1,y:(a.top+a.bottom)/2});if(o)return O.cursor(o.pos,o.assoc)}return O.cursor(n?i.to:i.from,n?1:-1)}function ml(e,t,n,r){let i=e.state.doc.lineAt(t.head),a=e.bidiSpans(i),o=e.textDirectionAt(i.from);for(let s=t,c=null;;){let t=fo(i,a,o,s,n),l=uo;if(!t){if(i.number==(n?e.state.doc.lines:1))return s;l=`
`,i=e.state.doc.line(i.number+(n?1:-1)),a=e.bidiSpans(i),t=n?O.cursor(i.from,-1):O.cursor(i.to,1)}if(!c){if(!r)return t;c=r(l)}else if(!c(l))return s;s=t}}function hl(e,t,n){let r=e.state.charCategorizer(t),i=r(n);return e=>{let t=r(e);return i==on.Space&&(i=t),i==t}}function gl(e,t,n,r){let i=t.head,a=n?1:-1;if(i==(n?e.state.doc.length:0))return O.cursor(i,t.assoc);let o=t.goalColumn,s,c=e.contentDOM.getBoundingClientRect(),l=e.coordsAtPos(i,t.assoc||((t.empty?n:t.head==t.from)?1:-1)),u=e.documentTop;if(l)o??=l.left-c.left,s=a<0?l.top:l.bottom;else{let t=e.viewState.lineBlockAt(i);o??=Math.min(c.right-c.left,e.defaultCharacterWidth*(i-t.from)),s=(a<0?t.top:t.bottom)+u}let d=c.left+o,f=e.viewState.heightOracle.textHeight>>1,p=r??f;for(let t=0;;t+=f){let r=s+(p+t)*a,i=xl(e,{x:d,y:r},!1,a);if(n?r>c.bottom:r<c.top)return O.cursor(i.pos,i.assoc);let l=e.coordsAtPos(i.pos,i.assoc),u=l?(l.top+l.bottom)/2:0;if(!l||(n?u>s:u<s))return O.cursor(i.pos,i.assoc,void 0,o)}}function _l(e,t,n){for(;;){let r=0;for(let i of e)i.between(t-1,t+1,(e,i,a)=>{if(t>e&&t<i){let a=r||n||(t-e<i-t?-1:1);t=a<0?e:i,r=a}});if(!r)return t}}function vl(e,t){let n=null;for(let r=0;r<t.ranges.length;r++){let i=t.ranges[r],a=null;if(i.empty){let t=_l(e,i.from,0);t!=i.from&&(a=O.cursor(t,-1))}else{let t=_l(e,i.from,-1),n=_l(e,i.to,1);(t!=i.from||n!=i.to)&&(a=i.undirectional?O.undirectionalRange(i.from,i.to):O.range(i.from==i.anchor?t:n,i.from==i.head?t:n))}a&&(n||=t.ranges.slice(),n[r]=a)}return n?O.create(n,t.mainIndex):t}function yl(e,t,n){let r=_l(e.state.facet(ps).map(t=>t(e)),n.from,t.head>n.from?-1:1);return r==n.from?n:O.cursor(r,r<n.from?1:-1)}var bl=class{constructor(e,t){this.pos=e,this.assoc=t}};function xl(e,t,n,r){let i=e.contentDOM.getBoundingClientRect(),a=i.top+e.viewState.paddingTop,{x:o,y:s}=t,c=s-a,l;for(;;){if(c<0)return new bl(0,1);if(c>e.viewState.docHeight)return new bl(e.state.doc.length,-1);if(l=e.elementAtHeight(c),r==null)break;if(l.type==L.Text){if(r<0?l.to<e.viewport.from:l.from>e.viewport.to)break;let t=e.docView.coordsAt(r<0?l.from:l.to,r>0?-1:1);if(t&&(r<0?t.top<=c+a:t.bottom>=c+a))break}let t=e.viewState.heightOracle.textHeight/2;c=r>0?l.bottom+t:l.top-t}if(e.viewport.from>=l.to||e.viewport.to<=l.from){if(n)return null;if(l.type==L.Text){let t=dl(e,i,l,o,s);return new bl(t,t==l.from?1:-1)}}if(l.type!=L.Text)return c<(l.top+l.bottom)/2?new bl(l.from,1):new bl(l.to,-1);let u=e.docView.lineAt(l.from,2);return u&&u.length==l.length||(u=e.docView.lineAt(l.from,-2)),new Sl(e,o,s,e.textDirectionAt(l.from)).scanTile(u,l.from)}var Sl=class{constructor(e,t,n,r){this.view=e,this.x=t,this.y=n,this.baseDir=r,this.line=null,this.spans=null}bidiSpansAt(e){return(!this.line||this.line.from>e||this.line.to<e)&&(this.line=this.view.state.doc.lineAt(e),this.spans=this.view.bidiSpans(this.line)),this}baseDirAt(e,t){let{line:n,spans:r}=this.bidiSpansAt(e);return r[to.find(r,e-n.from,-1,t)].level==this.baseDir}dirAt(e,t){let{line:n,spans:r}=this.bidiSpansAt(e);return r[to.find(r,e-n.from,-1,t)].dir}bidiIn(e,t){let{spans:n,line:r}=this.bidiSpansAt(e);return n.length>1||n.length&&(n[0].level!=this.baseDir||n[0].to+r.from<t)}scan(e,t,n=!1){let r=0,i=e.length-1,a=new Set,o=this.bidiIn(e[0],e[i]),s,c,l=-1,u=1e9,d;for(;r<i;){let n=i-r,f=r+i>>1;e:if(a.has(f)){for(let e=1;e<n;e++){let t=f+e;if(t>=i&&(t-=n),!a.has(t)){f=t;break e}}break}a.add(f);let p=t(f),m=0;if(p)for(let e=0;e<p.length;e++){let t=p[e];if(!(t.width==0&&p.length>1)){if(t.bottom<this.y)(!s||s.bottom<t.bottom)&&(s=t),m=1;else if(t.top>this.y)(!c||c.top>t.top)&&(c=t),m=-1;else{let e=t.left>this.x?this.x-t.left:t.right<this.x?this.x-t.right:0,n=Math.abs(e);n<u&&(l=f,u=n,d=t),e&&(m=e<0==(this.baseDir==B.LTR)?-1:1)}}}m==-1&&(!o||this.baseDirAt(e[f],1))?i=f:m==1&&(!o||this.baseDirAt(e[f+1],-1))&&(r=f+1)}if(!d){if(!c&&!s)return{i:0,after:!1};let n=s&&(!c||this.y-s.bottom<c.top-this.y)?s:c;return this.y=(n.top+n.bottom)/2,this.scan(e,t,!0)}if(u&&!n){let{top:n,bottom:r}=d;if(s&&s.bottom>(n+n+r)/3)return this.y=s.bottom-1,this.scan(e,t,!0);if(c&&c.top<(n+r+r)/3)return this.y=c.top+1,this.scan(e,t,!0)}let f=(o?this.dirAt(e[l],1):this.baseDir)==B.LTR;return{i:l,after:this.x>(d.left+d.right)/2==f}}scanText(e,t){let n=[];for(let r=0;r<e.length;r=E(e.text,r))n.push(t+r);n.push(t+e.length);let r=this.scan(n,r=>{let i=n[r]-t,a=n[r+1]-t;return da(e.dom,i,a).getClientRects()});return r.after?new bl(n[r.i+1],-1):new bl(n[r.i],1)}scanTile(e,t){if(!e.length)return new bl(t,1);if(e.children.length==1){let n=e.children[0];if(n.isText())return this.scanText(n,t);if(n.isComposite())return this.scanTile(n,t)}let n=[t];for(let r=0,i=t;r<e.children.length;r++)n.push(i+=e.children[r].length);let r=this.scan(n,t=>{let n=e.children[t];return n.flags&48?null:(z(n.dom)?n.dom:da(n.dom,0,n.length)).getClientRects()}),i=e.children[r.i],a=n[r.i];return i.isText()?this.scanText(i,a):i.isComposite()?this.scanTile(i,a):r.after?new bl(n[r.i+1],-1):new bl(a,1)}},Cl=`￿`,wl=class{constructor(e,t){this.points=e,this.text=``,this.afterBreak=!0,this.lineSeparator=t.state.facet(M.lineSeparator),this.top=t.contentDOM}append(e){this.text+=e,e.length&&(this.afterBreak=!1)}lineBreak(){this.text+=Cl,this.afterBreak=!0}readRange(e,t,n){for(let r=e;r;)if(t){let e=r.nextSibling;if(!e){r=r.parentNode;let e=H.get(r);if(e&&!e.parent)break;this.findPointAtEnd(r),(e?e.breakAfter:Ci(r))&&!this.isAtDocEnd(r)&&this.lineBreak()}else if(e==n)break;else r=e,t=!1}else{this.findPointBefore(r);let e=H.get(r),i=e&&e.overrideDOMText;if(i!=null){this.findPointInside(r,i.length);for(let e=i.iter();!e.next().done;)e.lineBreak?this.lineBreak():this.append(e.value)}else if(gi(r))this.readTextNode(r);else if(r.nodeName==`BR`)r.nextSibling&&this.lineBreak();else if(z(r)){(e?e.isBlock():Ci(r))&&!this.afterBreak&&this.lineBreak();let t=r.firstChild;if(t){if(t==n)break;r=t;continue}(e?e.breakAfter:Ci(r)&&!this.isAtDocEnd(r))&&this.lineBreak()}t=!0}return this}readTextNode(e){let t=e.nodeValue;for(let n of this.points)n.node==e&&(n.pos=this.text.length+Math.min(n.offset,t.length));for(let n=0,r=this.lineSeparator?null:/\r\n?|\n/g;;){let i=-1,a=1,o;if(this.lineSeparator?(i=t.indexOf(this.lineSeparator,n),a=this.lineSeparator.length):(o=r.exec(t))&&(i=o.index,a=o[0].length),this.append(t.slice(n,i<0?t.length:i)),i<0)break;if(this.lineBreak(),a>1)for(let t of this.points)t.node==e&&t.pos>this.text.length&&(t.pos-=a-1);n=i+a}}findPointBefore(e){let t=e.parentNode;for(let n of this.points)n.node==t&&t.childNodes[n.offset]==e&&(n.pos=this.text.length)}findPointAtEnd(e){for(let t of this.points)t.node==e&&t.offset==e.childNodes.length&&(t.pos=this.text.length)}findPointInside(e,t){for(let n of this.points)(gi(e)?n.node==e:e.contains(n.node))&&(n.pos=this.text.length+(Tl(e,n.node,n.offset)?t:0))}isAtDocEnd(e){let t;e:for(let n=e;;){let e=n.nextSibling;for(;!e;){let t=n.parentNode;if(!t||t==this.top)break e;n=t,e=n.nextSibling}let r=H.get(e);if(!r?.isWidget())return!1;r&&(t||=[]).push(r)}return!(t&&t.some(e=>e.overrideDOMText?.length))}};function Tl(e,t,n){for(;;){if(!t||n<Ti(t))return!1;if(t==e)return!0;n=Si(t)+1,t=t.parentNode}}var El=class{constructor(e,t){this.node=e,this.offset=t,this.pos=-1}},eu=class{constructor(e,t,n,r){this.typeOver=r,this.bounds=null,this.text=``,this.domChanged=t>-1;let{impreciseHead:i,impreciseAnchor:a}=e.docView,o=e.state.selection;if(e.state.readOnly&&t>-1)this.newSel=null;else if(t>-1&&(this.bounds=tu(e.docView.tile,t,n))){let t=i||a?[]:ou(e),n=new wl(t,e);this.bounds.startDOM?n.readRange(this.bounds.startDOM,!0,this.bounds.endDOM):e.contentDOM.firstChild&&n.readRange(e.contentDOM.firstChild,!1,this.bounds.endDOM),this.text=n.text,this.newSel=su(t,this.bounds.from)}else{let t=e.observer.selectionRange,n=i&&i.node==t.focusNode&&i.offset==t.focusOffset||!vi(e.contentDOM,t.focusNode)?o.main.head:e.docView.posFromDOM(t.focusNode,t.focusOffset),r=a&&a.node==t.anchorNode&&a.offset==t.anchorOffset||!vi(e.contentDOM,t.anchorNode)?o.main.anchor:e.docView.posFromDOM(t.anchorNode,t.anchorOffset),s=e.viewport;if((I.ios||I.chrome)&&n!=r&&Math.min(n,r)<=o.main.from&&Math.max(n,r)>=o.main.to&&(s.from>0||s.to<e.state.doc.length)){let t=Math.min(n,r),i=Math.max(n,r),a=s.from-t,c=s.to-i;a!=0&&a!=1&&t!=0||c!=0&&c!=-1&&i!=e.state.doc.length||r==o.main.anchor&&!o.main.empty||(n=0,r=e.state.doc.length)}if(e.inputState.composing>-1&&o.ranges.length>1)this.newSel=o.replaceRange(O.range(r,n));else if(e.lineWrapping&&r==n&&!(o.main.empty&&o.main.head==n)&&e.inputState.lastTouchTime>Date.now()-100){let t=e.coordsAtPos(n,-1),r=0;t&&(r=e.inputState.lastTouchY<=t.bottom?-1:1),this.newSel=O.create([O.cursor(n,r)])}else this.newSel=O.single(r,n)}}};function tu(e,t,n){let r=null,i=null,a=(e,o)=>{for(let s=0;s<e.children.length&&!i;s++){let c=e.children[s],l=o+c.length;c.dom.parentNode==e.dom&&(l<t?r=c:o>n?i=c:(o<t||l>n)&&a(c,o)),o=l+c.breakAfter}};return a(e,0),{from:r?r.posAtEnd+r.breakAfter:0,to:i?i.posAtStart:e.length,startDOM:r?r.dom:null,endDOM:i?i.dom:null}}function nu(e,t){let n,{newSel:r}=t,{state:i}=e,a=i.selection.main,o=e.inputState.lastKeyTime>Date.now()-100?e.inputState.lastKeyCode:-1;if(t.bounds){let{from:e,to:r}=t.bounds,s=a.from,c=null;(o===8||I.android&&t.text.length<r-e)&&(s=a.to,c=`end`);let l=i.doc.sliceString(e,r,Cl),u,d;!a.empty&&a.from>=e&&a.to<=r&&(t.typeOver||l!=t.text)&&l.slice(0,a.from-e)==t.text.slice(0,a.from-e)&&l.slice(a.to-e)==t.text.slice(u=t.text.length-(l.length-(a.to-e)))?n={from:a.from,to:a.to,insert:w.of(t.text.slice(a.from-e,u).split(Cl))}:(d=au(l,t.text,s-e,c))&&(I.chrome&&o==13&&d.toB==d.from+2&&t.text.slice(d.from,d.toB)==`￿￿`&&d.toB--,n={from:e+d.from,to:e+d.toA,insert:w.of(t.text.slice(d.from,d.toB).split(Cl))})}else r&&(!e.hasFocus&&i.facet(rs)||cu(r,a))&&(r=null);if(!n&&!r)return!1;if((I.mac||I.android)&&n&&n.from==n.to&&n.from==a.head-1&&/^\. ?$/.test(n.insert.toString())&&e.contentDOM.getAttribute(`autocorrect`)==`off`?(r&&n.insert.length==2&&(r=O.single(r.main.anchor-1,r.main.head-1)),n={from:n.from,to:n.to,insert:w.of([n.insert.toString().replace(`.`,` `)])}):i.doc.lineAt(a.from).to<a.to&&e.docView.lineHasWidget(a.to)&&e.inputState.insertingTextAt>Date.now()-50?n={from:a.from,to:a.to,insert:i.toText(e.inputState.insertingText)}:I.chrome&&n&&n.from==n.to&&n.from==a.head&&n.insert.toString()==`
 `&&e.lineWrapping&&(r&&=O.single(r.main.anchor-1,r.main.head-1),n={from:a.from,to:a.to,insert:w.of([` `])}),n)return ru(e,n,r,o);if(r&&!cu(r,a)){let t=!1,n=`select`;return e.inputState.lastSelectionTime>Date.now()-50&&(e.inputState.lastSelectionOrigin==`select`&&(t=!0),(n=e.inputState.lastSelectionOrigin)==`select.pointer`&&(r=vl(i.facet(ps).map(t=>t(e)),r))),e.dispatch({selection:r,scrollIntoView:t,userEvent:n}),!0}return!1}function ru(e,t,n,r=-1){if(I.ios&&e.inputState.flushIOSKey(t))return!0;let i=e.state.selection.main;if(I.android&&(t.to==i.to&&(t.from==i.from||t.from==i.from-1&&e.state.sliceDoc(t.from,i.from)==` `)&&t.insert.length==1&&t.insert.lines==2&&fa(e.contentDOM,`Enter`,13)||(t.from==i.from-1&&t.to==i.to&&t.insert.length==0||r==8&&t.insert.length<t.to-t.from&&t.to>i.head)&&fa(e.contentDOM,`Backspace`,8)||t.from==i.from&&t.to==i.to+1&&t.insert.length==0&&fa(e.contentDOM,`Delete`,46)))return!0;let a=t.insert.toString();e.inputState.composing>=0&&e.inputState.composing++;let o,s=()=>o||=iu(e,t,n);return e.state.facet(yo).some(n=>n(e,t.from,t.to,a,s))||e.dispatch(s()),!0}function iu(e,t,n){let r,i=e.state,a=i.selection.main,o=-1;if(t.from==t.to&&t.from<a.from||t.from>a.to){let n=t.from<a.from?-1:1,r=n<0?a.from:a.to,s=_l(i.facet(ps).map(t=>t(e)),r,n);t.from==s&&(o=s)}if(o>-1)r={changes:t,selection:O.cursor(t.from+t.insert.length,-1)};else if(t.from>=a.from&&t.to<=a.to&&t.to-t.from>=(a.to-a.from)/3&&(!n||n.main.empty&&n.main.from==t.from+t.insert.length)&&e.inputState.composing<0){let n=a.from<t.from?i.sliceDoc(a.from,t.from):``,o=a.to>t.to?i.sliceDoc(t.to,a.to):``;r=i.replaceSelection(e.state.toText(n+t.insert.sliceString(0,void 0,e.state.lineBreak)+o))}else{let o=i.changes(t),s=n&&n.main.to<=o.newLength?n.main:void 0;if(i.selection.ranges.length>1&&(e.inputState.composing>=0||e.inputState.compositionPendingChange)&&t.to<=a.to+10&&t.to>=a.to-10){let c=e.state.sliceDoc(t.from,t.to),l,u=n&&tl(e,n.main.head);if(u){let e=t.insert.length-(t.to-t.from);l={from:u.from,to:u.to-e}}else l=e.state.doc.lineAt(a.head);let d=a.to-t.to;r=i.changeByRange(n=>{if(n.from==a.from&&n.to==a.to)return{changes:o,range:s||n.map(o)};let r=n.to-d,u=r-c.length;if(e.state.sliceDoc(u,r)!=c||r>=l.from&&u<=l.to)return{range:n};let f=i.changes({from:u,to:r,insert:t.insert}),p=n.to-a.to;return{changes:f,range:s?O.range(Math.max(0,s.anchor+p),Math.max(0,s.head+p)):n.map(f)}})}else r={changes:o,selection:s&&i.selection.replaceRange(s)}}let s=`input.type`;return(e.composing||e.inputState.compositionPendingChange&&e.inputState.compositionEndedAt>Date.now()-50)&&(e.inputState.compositionPendingChange=!1,s+=`.compose`,e.inputState.compositionFirstChange&&(s+=`.start`,e.inputState.compositionFirstChange=!1)),i.update(r,{userEvent:s,scrollIntoView:!0})}function au(e,t,n,r){let i=Math.min(e.length,t.length),a=0;for(;a<i&&e.charCodeAt(a)==t.charCodeAt(a);)a++;if(a==i&&e.length==t.length)return null;let o=e.length,s=t.length;for(;o>0&&s>0&&e.charCodeAt(o-1)==t.charCodeAt(s-1);)o--,s--;if(r==`end`){let e=Math.max(0,a-Math.min(o,s));n-=o+e-a}if(o<a&&e.length<t.length){let e=n<=a&&n>=o?a-n:0;a-=e,s=a+(s-o),o=a}else if(s<a){let e=n<=a&&n>=s?a-n:0;a-=e,o=a+(o-s),s=a}return{from:a,toA:o,toB:s}}function ou(e){let t=[];if(e.root.activeElement!=e.contentDOM)return t;let{anchorNode:n,anchorOffset:r,focusNode:i,focusOffset:a}=e.observer.selectionRange;return n&&(t.push(new El(n,r)),i!=n||a!=r)&&t.push(new El(i,a)),t}function su(e,t){if(e.length==0)return null;let n=e[0].pos,r=e.length==2?e[1].pos:n;return n<0||r<0?null:n==r?O.create([O.cursor(r+t,-1)]):O.single(n+t,r+t)}function cu(e,t){return t.head==e.main.head&&t.anchor==e.main.anchor}var lu=class{setSelectionOrigin(e){this.lastSelectionOrigin=e,this.lastSelectionTime=Date.now()}constructor(e){this.view=e,this.lastKeyCode=0,this.lastKeyTime=0,this.touchActive=!1,this.lastTouchTime=0,this.lastTouchX=0,this.lastTouchY=0,this.lastFocusTime=0,this.lastScrollTop=0,this.lastScrollLeft=0,this.lastWheelEvent=0,this.pendingIOSKey=void 0,this.lastIOSMomentumScroll=0,this.tabFocusMode=-1,this.lastSelectionOrigin=null,this.lastSelectionTime=0,this.lastContextMenu=0,this.scrollHandlers=[],this.handlers=Object.create(null),this.composing=-1,this.compositionFirstChange=null,this.compositionEndedAt=0,this.compositionPendingKey=!1,this.compositionPendingChange=!1,this.insertingText=``,this.insertingTextAt=0,this.mouseSelection=null,this.draggedContent=null,this.androidSelection=-1,this.androidSelectionNeedsFlush=!1,this.contentOffset=null,this.handleEvent=this.handleEvent.bind(this),this.notifiedFocused=e.hasFocus,I.safari&&e.contentDOM.addEventListener(`input`,()=>null),I.gecko&&vd(e.contentDOM.ownerDocument)}handleEvent(e){Su(this.view,e)&&!this.ignoreDuringComposition(e)&&(e.type==`keydown`&&this.keydown(e)||(this.view.updateState==0?this.runHandlers(e.type,e):Promise.resolve().then(()=>this.runHandlers(e.type,e))))}runHandlers(e,t){let n=this.handlers[e];if(n){for(let e of n.observers)e(this.view,t);for(let e of n.handlers){if(t.defaultPrevented)break;if(e(this.view,t)){t.preventDefault();break}}}}ensureHandlers(e){let t=fu(e),n=this.handlers,r=this.view.contentDOM;for(let e in t)if(e!=`scroll`){let i=!t[e].handlers.length,a=n[e];a&&i!=!a.handlers.length&&(r.removeEventListener(e,this.handleEvent),a=null),a||r.addEventListener(e,this.handleEvent,{passive:i})}for(let e in n)e!=`scroll`&&!t[e]&&r.removeEventListener(e,this.handleEvent);this.handlers=t}keydown(e){if(this.lastKeyCode=e.keyCode,this.lastKeyTime=Date.now(),this.composing>=0&&e.isComposing===!1&&gd(this.view),e.keyCode==9&&this.tabFocusMode>-1&&(!this.tabFocusMode||Date.now()<=this.tabFocusMode))return!0;if(this.tabFocusMode>0&&e.keyCode!=27&&hu.indexOf(e.keyCode)<0&&(this.tabFocusMode=-1),I.android&&I.chrome&&!e.synthetic&&(e.keyCode==13||e.keyCode==8))return this.view.observer.delayAndroidKey(e.key,e.keyCode),!0;if(I.ios&&!e.synthetic&&!e.altKey&&!e.metaKey&&(pu.some(t=>t.keyCode==e.keyCode)&&!e.ctrlKey||mu.indexOf(e.key)>-1&&e.ctrlKey)){let t={ctrlKey:e.ctrlKey,altKey:e.altKey,metaKey:e.metaKey,shiftKey:e.shiftKey};t.shiftKey&&I.ios&&!/^(off|none)$/.test(this.view.contentDOM.autocapitalize)&&uu(this.view.win)&&(t.shiftKey=!1);let n=this.pendingIOSKey={key:e.key,keyCode:e.keyCode,mods:t};return setTimeout(()=>{this.pendingIOSKey==n&&this.flushIOSKey()},50),!0}return e.keyCode!=229&&this.view.observer.forceFlush(),!1}flushIOSKey(e){let t=this.pendingIOSKey;return!t||this.view.observer.pendingRecords().length||t.key==`Enter`&&e&&e.from<e.to&&/^\S+$/.test(e.insert.toString())?!1:(this.pendingIOSKey=void 0,fa(this.view.contentDOM,t.key,t.keyCode,t.mods))}offsetContentBy(e,t){this.contentOffset?this.contentOffset.offset+=e:this.contentOffset={offset:e,scroller:t,timeout:0},this.view.scrollDOM.style.setProperty(`--scroll-offset`,-e+`px`),this.scheduleContentOffsetClear()}scheduleContentOffsetClear(){this.contentOffset&&(this.view.win.clearTimeout(this.contentOffset.timeout),this.contentOffset.timeout=this.view.win.setTimeout(()=>this.clearContentOffset(),300))}clearContentOffset(){let e=this.contentOffset;e&&(this.contentOffset=null,this.view.win.clearTimeout(e.timeout),this.view.scrollDOM.style.removeProperty(`--scroll-offset`),e.scroller?e.scroller.scrollTop+=e.offset:this.view.win.scrollBy(0,e.offset))}ignoreDuringComposition(e){return!/^key/.test(e.type)||e.synthetic?!1:this.composing>0?!0:I.safari&&!I.ios&&this.compositionPendingKey&&Date.now()-this.compositionEndedAt<100?(this.compositionPendingKey=!1,!0):!1}startMouseSelection(e){this.mouseSelection&&this.mouseSelection.destroy(),this.mouseSelection=e}update(e){this.view.observer.update(e),this.mouseSelection&&this.mouseSelection.update(e),this.draggedContent&&e.docChanged&&(this.draggedContent=this.draggedContent.map(e.changes)),e.transactions.length&&(this.lastKeyCode=this.lastSelectionTime=0)}destroy(){this.mouseSelection&&this.mouseSelection.destroy(),this.contentOffset&&this.view.win.clearTimeout(this.contentOffset.timeout)}scheduleAndroidSelectionEnd(){this.view.win.clearTimeout(this.androidSelection),this.androidSelection=this.view.win.setTimeout(()=>this.endAndroidSelection(),1e3)}endAndroidSelection(){this.androidSelection>-1&&(this.view.win.clearTimeout(this.androidSelection),this.androidSelection=-1,this.androidSelectionNeedsFlush&&(this.androidSelectionNeedsFlush=!1,this.view.docView.updateSelection(!0)))}};function uu(e){return e.visualViewport?e.visualViewport.height*e.visualViewport.scale/e.document.documentElement.clientHeight<.85:!1}function du(e,t){return(n,r)=>{try{return t.call(e,r,n)}catch(e){ns(n.state,e)}}}function fu(e){let t=Object.create(null);function n(e){return t[e]||(t[e]={observers:[],handlers:[]})}for(let t of e){let e=t.spec,r=e&&e.plugin.domEventHandlers,i=e&&e.plugin.domEventObservers;if(r)for(let e in r){let i=r[e];i&&n(e).handlers.push(du(t.value,i))}if(i)for(let e in i){let r=i[e];r&&n(e).observers.push(du(t.value,r))}}for(let e in Cu)n(e).handlers.push(Cu[e]);for(let e in U)n(e).observers.push(U[e]);return t}var pu=[{key:`Backspace`,keyCode:8,inputType:`deleteContentBackward`},{key:`Enter`,keyCode:13,inputType:`insertParagraph`},{key:`Enter`,keyCode:13,inputType:`insertLineBreak`},{key:`Delete`,keyCode:46,inputType:`deleteContentForward`}],mu=`dthko`,hu=[16,17,18,20,91,92,224,225],gu=6;function _u(e){return Math.max(0,e)*.7+8}function vu(e,t){return Math.max(Math.abs(e.clientX-t.clientX),Math.abs(e.clientY-t.clientY))}var yu=class{constructor(e,t,n,r){this.view=e,this.startEvent=t,this.style=n,this.mustSelect=r,this.scrollSpeed={x:0,y:0},this.scrolling=-1,this.lastEvent=t,this.scrollParents=ia(e.contentDOM),this.atoms=e.state.facet(ps).map(t=>t(e));let i=e.contentDOM.ownerDocument;i.addEventListener(`mousemove`,this.move=this.move.bind(this)),i.addEventListener(`mouseup`,this.up=this.up.bind(this)),this.extend=t.shiftKey,this.multiple=e.state.facet(M.allowMultipleSelections)&&bu(e,t),this.dragging=xu(e,t)&&od(t)==1?null:!1}start(e){this.dragging===!1&&this.select(e)}move(e){if(e.buttons==0)return this.destroy();if(this.dragging||this.dragging==null&&vu(this.startEvent,e)<10)return;this.select(this.lastEvent=e);let t=0,n=0,r=0,i=0,a=this.view.win.innerWidth,o=this.view.win.innerHeight;this.scrollParents.x&&({left:r,right:a}=this.scrollParents.x.getBoundingClientRect()),this.scrollParents.y&&({top:i,bottom:o}=this.scrollParents.y.getBoundingClientRect());let s=ea({left:r,right:a,top:i,bottom:o},ys(this.view));e.clientX<=s.left+gu?t=-_u(s.left-e.clientX):e.clientX>=s.right-gu&&(t=_u(e.clientX-s.right)),e.clientY<=s.top+gu?n=-_u(s.top-e.clientY):e.clientY>=s.bottom-gu&&(n=_u(e.clientY-s.bottom)),this.setScrollSpeed(t,n)}up(e){this.dragging??this.select(this.lastEvent),this.dragging||e.preventDefault(),this.destroy()}destroy(){this.setScrollSpeed(0,0);let e=this.view.contentDOM.ownerDocument;e.removeEventListener(`mousemove`,this.move),e.removeEventListener(`mouseup`,this.up),this.view.inputState.mouseSelection=this.view.inputState.draggedContent=null}setScrollSpeed(e,t){this.scrollSpeed={x:e,y:t},e||t?this.scrolling<0&&(this.scrolling=setInterval(()=>this.scroll(),50)):this.scrolling>-1&&(clearInterval(this.scrolling),this.scrolling=-1)}scroll(){let{x:e,y:t}=this.scrollSpeed;e&&this.scrollParents.x&&(this.scrollParents.x.scrollLeft+=e,e=0),t&&this.scrollParents.y&&(this.scrollParents.y.scrollTop+=t,t=0),(e||t)&&this.view.win.scrollBy(e,t),this.dragging===!1&&this.select(this.lastEvent)}select(e){let{view:t}=this,n=vl(this.atoms,this.style.get(e,this.extend,this.multiple));(this.mustSelect||!n.eq(t.state.selection,this.dragging===!1))&&this.view.dispatch({selection:n,userEvent:`select.pointer`}),this.mustSelect=!1}update(e){e.transactions.some(e=>e.isUserEvent(`input.type`))?this.destroy():this.style.update(e)&&setTimeout(()=>this.select(this.lastEvent),20)}};function bu(e,t){let n=e.state.facet(mo);return n.length?n[0](t):I.mac?t.metaKey:t.ctrlKey}function xu(e,t){let{main:n}=e.state.selection;if(n.empty)return!1;let r=_i(e.root);if(!r||r.rangeCount==0)return!0;let i=r.getRangeAt(0).getClientRects();for(let e=0;e<i.length;e++){let n=i[e];if(n.left<=t.clientX&&n.right>=t.clientX&&n.top<=t.clientY&&n.bottom>=t.clientY)return!0}return!1}function Su(e,t){if(!t.bubbles)return!0;if(t.defaultPrevented)return!1;for(let n=t.target,r;n!=e.contentDOM;n=n.parentNode)if(!n||n.nodeType==11||(r=H.get(n))&&r.isWidget()&&!r.isHidden&&r.widget.ignoreEvent(t))return!1;return!0}var Cu=Object.create(null),U=Object.create(null),wu=I.ie&&I.ie_version<15||I.ios&&I.webkit_version<604;function Tu(e){let t=e.dom.parentNode;if(!t)return;let n=t.appendChild(document.createElement(`textarea`));n.style.cssText=`position: fixed; left: -10000px; top: 10px`,n.focus(),setTimeout(()=>{e.focus(),n.remove(),ed(e,n.value)},50)}function Eu(e,t,n){for(let r of e.facet(t))n=r(n,e);return n}function ed(e,t){t=Eu(e.state,xo,t);let{state:n}=e,r,i=1,a=n.toText(t),o=a.lines==n.selection.ranges.length;if(fd!=null&&n.selection.ranges.every(e=>e.empty)&&fd==a.toString()){let e=-1;r=n.changeByRange(r=>{let s=n.doc.lineAt(r.from);if(s.from==e)return{range:r};e=s.from;let c=n.toText((o?a.line(i++).text:t)+n.lineBreak);return{changes:{from:s.from,insert:c},range:O.cursor(r.from+c.length,-1)}})}else r=o?n.changeByRange(e=>{let t=a.line(i++);return{changes:{from:e.from,to:e.to,insert:t.text},range:O.cursor(e.from+t.length,-1)}}):n.replaceSelection(a);e.dispatch(r,{userEvent:`input.paste`,scrollIntoView:!0})}U.scroll=e=>{let t=e.inputState;t.lastScrollTop=e.scrollDOM.scrollTop,t.lastScrollLeft=e.scrollDOM.scrollLeft,I.ios&&(t.touchActive||(t.lastIOSMomentumScroll=Date.now()),e.inputState.scheduleContentOffsetClear())},U.wheel=U.mousewheel=e=>{e.inputState.lastWheelEvent=Date.now()},Cu.keydown=(e,t)=>(e.inputState.setSelectionOrigin(`select`),t.keyCode==27&&e.inputState.tabFocusMode!=0&&(e.inputState.tabFocusMode=Date.now()+2e3),!1),U.touchstart=(e,t)=>{let n=e.inputState,r=t.targetTouches[0];n.touchActive=!0,n.lastTouchTime=Date.now(),r&&(n.lastTouchX=r.clientX,n.lastTouchY=r.clientY),n.setSelectionOrigin(`select.pointer`)},U.touchmove=e=>{e.inputState.setSelectionOrigin(`select.pointer`)},U.touchend=U.touchcancel=(e,t)=>{e.inputState.touchActive=!1},Cu.mousedown=(e,t)=>{if(e.observer.flush(),e.inputState.lastTouchTime>Date.now()-2e3)return!1;let n=null;for(let r of e.state.facet(go))if(n=r(e,t))break;if(!n&&t.button==0&&(n=sd(e,t)),n){let r=!e.hasFocus;e.inputState.startMouseSelection(new yu(e,t,n,r)),r&&e.observer.ignore(()=>{la(e.contentDOM);let t=e.root.activeElement;t&&!t.contains(e.contentDOM)&&t.blur()});let i=e.inputState.mouseSelection;if(i)return i.start(t),i.dragging===!1}else e.inputState.setSelectionOrigin(`select.pointer`);return!1};function td(e,t,n,r){if(r==1)return O.cursor(t,n);if(r==2)return ul(e.state,t,n);{let r=e.docView.lineAt(t,n),i=e.state.doc.lineAt(r?r.posAtEnd:t),a=r?r.posAtStart:i.from,o=r?r.posAtEnd:i.to;return o<e.state.doc.length&&o==i.to&&o++,O.undirectionalRange(a,o)}}var nd=I.ie&&I.ie_version<=11,rd=null,id=0,ad=0;function od(e){if(!nd)return e.detail;let t=rd,n=ad;return rd=e,ad=Date.now(),id=!t||n>Date.now()-400&&Math.abs(t.clientX-e.clientX)<2&&Math.abs(t.clientY-e.clientY)<2?(id+1)%3:1}function sd(e,t){let n=e.posAndSideAtCoords({x:t.clientX,y:t.clientY},!1),r=od(t),i=e.state.selection;return{update(e){e.docChanged&&(n.pos=e.changes.mapPos(n.pos),i=i.map(e.changes))},get(t,a,o){let s=e.posAndSideAtCoords({x:t.clientX,y:t.clientY},!1),c,l=td(e,s.pos,s.assoc,r);if(n.pos!=s.pos&&!a){let t=td(e,n.pos,n.assoc,r),i=Math.min(t.from,l.from),a=Math.max(t.to,l.to);l=i<l.from?O.range(i,a,l.assoc):O.range(a,i,l.assoc)}return a?i.replaceRange(i.main.extend(l.from,l.to,l.assoc)):o&&r==1&&i.ranges.length>1&&(c=cd(i,s.pos))?c:o?i.addRange(l):O.create([l])}}}function cd(e,t){for(let n=0;n<e.ranges.length;n++){let{from:r,to:i}=e.ranges[n];if(r<=t&&i>=t)return O.create(e.ranges.slice(0,n).concat(e.ranges.slice(n+1)),e.mainIndex==n?0:e.mainIndex-+(e.mainIndex>n))}return null}Cu.dragstart=(e,t)=>{let{selection:{main:n}}=e.state;if(t.target.draggable){let r=e.docView.tile.nearest(t.target);if(r&&r.isWidget()){let e=r.posAtStart,t=e+r.length;(e>=n.to||t<=n.from)&&(n=O.undirectionalRange(e,t))}}let{inputState:r}=e;return r.mouseSelection&&(r.mouseSelection.dragging=!0),r.draggedContent=n,t.dataTransfer&&(t.dataTransfer.setData(`Text`,Eu(e.state,So,e.state.sliceDoc(n.from,n.to))),t.dataTransfer.effectAllowed=`copyMove`),!1},Cu.dragend=e=>(e.inputState.draggedContent=null,!1);function ld(e,t,n,r){if(!(n=Eu(e.state,xo,n)))return;let i=e.posAtCoords({x:t.clientX,y:t.clientY},!1),{draggedContent:a}=e.inputState,o=r&&a&&function(e,t){let n=e.state.facet(ho);return n.length?n[0](t):I.mac?!t.altKey:!t.ctrlKey}(e,t)?{from:a.from,to:a.to}:null,s={from:i,insert:n},c=e.state.changes(o?[o,s]:s);e.focus(),e.dispatch({changes:c,selection:{anchor:c.mapPos(i,-1),head:c.mapPos(i,1)},userEvent:o?`move.drop`:`input.drop`}),e.inputState.draggedContent=null}Cu.drop=(e,t)=>{if(!t.dataTransfer)return!1;if(e.state.readOnly)return!0;let n=t.dataTransfer.files;if(n&&n.length){let r=Array(n.length),i=0,a=()=>{++i==n.length&&ld(e,t,r.filter(e=>e!=null).join(e.state.lineBreak),!1)};for(let e=0;e<n.length;e++){let t=new FileReader;t.onerror=a,t.onload=()=>{/[\x00-\x08\x0e-\x1f]{2}/.test(t.result)||(r[e]=t.result),a()},t.readAsText(n[e])}return!0}{let n=t.dataTransfer.getData(`Text`);if(n)return ld(e,t,n,!0),!0}return!1},Cu.paste=(e,t)=>{if(e.state.readOnly)return!0;e.observer.flush();let n=wu?null:t.clipboardData;return n?(ed(e,n.getData(`text/plain`)||n.getData(`text/uri-list`)),!0):(Tu(e),!1)};function ud(e,t){let n=e.dom.parentNode;if(!n)return;let r=n.appendChild(document.createElement(`textarea`));r.style.cssText=`position: fixed; left: -10000px; top: 10px`,r.value=t,r.focus(),r.selectionEnd=t.length,r.selectionStart=0,setTimeout(()=>{r.remove(),e.focus()},50)}function dd(e){let t=[],n=[],r=!1;for(let r of e.selection.ranges)r.empty||(t.push(e.sliceDoc(r.from,r.to)),n.push(r));if(!t.length){let i=-1;for(let{from:r}of e.selection.ranges){let a=e.doc.lineAt(r);a.number>i&&(t.push(a.text),n.push({from:a.from,to:Math.min(e.doc.length,a.to+1)})),i=a.number}r=!0}return{text:Eu(e,So,t.join(e.lineBreak)),ranges:n,linewise:r}}var fd=null;Cu.copy=Cu.cut=(e,t)=>{if(!yi(e.contentDOM,e.observer.selectionRange))return!1;let{text:n,ranges:r,linewise:i}=dd(e.state);if(!n&&!i)return!1;fd=i?n:null,t.type==`cut`&&!e.state.readOnly&&e.dispatch({changes:r,scrollIntoView:!0,userEvent:`delete.cut`});let a=wu?null:t.clipboardData;return a?(a.clearData(),a.setData(`text/plain`,n),!0):(ud(e,n),!1)};var pd=xt.define();function md(e,t){let n=[];for(let r of e.facet(bo)){let i=r(e,t);i&&n.push(i)}return n.length?e.update({effects:n,annotations:pd.of(!0)}):null}function hd(e){setTimeout(()=>{let t=e.hasFocus;if(t!=e.inputState.notifiedFocused){let n=md(e.state,t);n?e.dispatch(n):e.update([])}},10)}U.focus=e=>{e.inputState.lastFocusTime=Date.now(),!e.scrollDOM.scrollTop&&(e.inputState.lastScrollTop||e.inputState.lastScrollLeft)&&(e.scrollDOM.scrollTop=e.inputState.lastScrollTop,e.scrollDOM.scrollLeft=e.inputState.lastScrollLeft),hd(e)},U.blur=e=>{e.observer.clearSelectionRange(),hd(e)},U.compositionstart=U.compositionupdate=(e,t)=>{if(!e.observer.editContext&&(e.inputState.compositionFirstChange??(e.inputState.compositionFirstChange=!0),e.inputState.composing<0)){let{main:t}=e.state.selection;!t.empty&&e.lineBlockAt(t.from).from!=e.lineBlockAt(t.to).from&&!e.state.readOnly&&e.dispatch({changes:e.state.selection.ranges.filter(e=>!e.empty).map(e=>({from:e.from,to:e.to})),userEvent:`input`}),e.inputState.composing=0}};var gd=U.compositionend=e=>{e.observer.editContext||(e.inputState.composing=-1,e.inputState.compositionEndedAt=Date.now(),e.inputState.compositionPendingKey=!0,e.inputState.compositionPendingChange=e.observer.pendingRecords().length>0,e.inputState.compositionFirstChange=null,I.chrome&&I.android?e.observer.flushSoon():e.inputState.compositionPendingChange?Promise.resolve().then(()=>e.observer.flush()):setTimeout(()=>{e.inputState.composing<0&&e.docView.hasComposition&&e.update([])},50))};U.contextmenu=e=>{e.inputState.endAndroidSelection(),e.inputState.lastContextMenu=Date.now()},Cu.beforeinput=(e,t)=>{if(e.inputState.composing>=0&&t.isComposing===!1&&gd(e),(t.inputType==`insertText`||t.inputType==`insertCompositionText`)&&(e.inputState.insertingText=t.data,e.inputState.insertingTextAt=Date.now()),t.inputType==`insertReplacementText`&&e.observer.editContext){let n=t.dataTransfer?.getData(`text/plain`),r=t.getTargetRanges();if(n&&r.length){let t=r[0];return ru(e,{from:e.posAtDOM(t.startContainer,t.startOffset),to:e.posAtDOM(t.endContainer,t.endOffset),insert:e.state.toText(n)},null),!0}}let n;if(I.chrome&&I.android&&(n=pu.find(e=>e.inputType==t.inputType))&&(e.observer.delayAndroidKey(n.key,n.keyCode),n.key==`Backspace`||n.key==`Delete`)){let t=window.visualViewport?.height||0;setTimeout(()=>{(window.visualViewport?.height||0)>t+10&&e.hasFocus&&(e.contentDOM.blur(),e.focus())},100)}return I.ios&&t.inputType==`deleteContentForward`&&e.observer.flushSoon(),I.safari&&t.inputType==`insertText`&&e.inputState.composing>=0&&setTimeout(()=>U.compositionend(e,t),20),!1};var _d=new Set;function vd(e){_d.has(e)||(_d.add(e),e.addEventListener(`copy`,()=>{}),e.addEventListener(`cut`,()=>{}))}var yd=[`pre-wrap`,`normal`,`pre-line`,`break-spaces`],bd=!1;function xd(){bd=!1}var Sd=class{constructor(e){this.lineWrapping=e,this.doc=w.empty,this.heightSamples={},this.lineHeight=14,this.charWidth=7,this.textHeight=14,this.lineLength=30}heightForGap(e,t){let n=this.doc.lineAt(t).number-this.doc.lineAt(e).number+1;return this.lineWrapping&&(n+=Math.max(0,Math.ceil((t-e-n*this.lineLength*.5)/this.lineLength))),this.lineHeight*n}heightForLine(e){return this.lineWrapping?(1+Math.max(0,Math.ceil((e-this.lineLength)/Math.max(1,this.lineLength-5))))*this.lineHeight:this.lineHeight}setDoc(e){return this.doc=e,this}mustRefreshForWrapping(e){return yd.indexOf(e)>-1!=this.lineWrapping}mustRefreshForHeights(e){let t=!1;for(let n=0;n<e.length;n++){let r=e[n];r<0?n++:this.heightSamples[Math.floor(r*10)]||(t=!0,this.heightSamples[Math.floor(r*10)]=!0)}return t}refresh(e,t,n,r,i,a){let o=yd.indexOf(e)>-1,s=Math.abs(t-this.lineHeight)>.3||this.lineWrapping!=o;if(this.lineWrapping=o,this.lineHeight=t,this.charWidth=n,this.textHeight=r,this.lineLength=i,s){this.heightSamples={};for(let e=0;e<a.length;e++){let t=a[e];t<0?e++:this.heightSamples[Math.floor(t*10)]=!0}}return s}},Cd=class{constructor(e,t){this.from=e,this.heights=t,this.index=0}get more(){return this.index<this.heights.length}},wd=class e{constructor(e,t,n,r,i){this.from=e,this.length=t,this.top=n,this.height=r,this._content=i}get type(){return typeof this._content==`number`?L.Text:Array.isArray(this._content)?this._content:this._content.type}get to(){return this.from+this.length}get bottom(){return this.top+this.height}get widget(){return this._content instanceof di?this._content.widget:null}get widgetLineBreaks(){return typeof this._content==`number`?this._content:0}join(t){let n=(Array.isArray(this._content)?this._content:[this]).concat(Array.isArray(t._content)?t._content:[t]);return new e(this.from,this.length+t.length,this.top,this.height+t.height,n)}},W=(function(e){return e[e.ByPos=0]=`ByPos`,e[e.ByHeight=1]=`ByHeight`,e[e.ByPosNoHeight=2]=`ByPosNoHeight`,e})(W||={}),Td=.001,Ed=class e{constructor(e,t,n=2){this.length=e,this.height=t,this.flags=n}get outdated(){return(this.flags&2)>0}set outdated(e){this.flags=(e?2:0)|this.flags&-3}setHeight(e){this.height!=e&&(Math.abs(this.height-e)>Td&&(bd=!0),this.height=e)}replace(t,n,r){return e.of(r)}decomposeLeft(e,t){t.push(this)}decomposeRight(e,t){t.push(this)}applyChanges(e,t,n,r){let i=this,a=n.doc;for(let o=r.length-1;o>=0;o--){let{fromA:s,toA:c,fromB:l,toB:u}=r[o],d=i.lineAt(s,W.ByPosNoHeight,n.setDoc(t),0,0),f=d.to>=c?d:i.lineAt(c,W.ByPosNoHeight,n,0,0);for(u+=f.to-c,c=f.to;o>0&&d.from<=r[o-1].toA;)s=r[o-1].fromA,l=r[o-1].fromB,o--,s<d.from&&(d=i.lineAt(s,W.ByPosNoHeight,n,0,0));l+=d.from-s,s=d.from;let p=lf.build(n.setDoc(a),e,l,u);i=ef(i,i.replace(s,c,p))}return i.updateHeight(n,0)}static empty(){return new rf(0,0,0)}static of(t){if(t.length==1)return t[0];let n=0,r=t.length,i=0,a=0;for(;;)if(n==r){if(i>a*2){let e=t[n-1];e.break?t.splice(--n,1,e.left,null,e.right):t.splice(--n,1,e.left,e.right),r+=1+e.break,i-=e.size}else if(a>i*2){let e=t[r];e.break?t.splice(r,1,e.left,null,e.right):t.splice(r,1,e.left,e.right),r+=2+e.break,a-=e.size}else break}else if(i<a){let e=t[n++];e&&(i+=e.size)}else{let e=t[--r];e&&(a+=e.size)}let o=!1;return t[n-1]==null?(o=!0,n--):t[n]??(o=!0,r++),new of(e.of(t.slice(0,n)),o,e.of(t.slice(r)))}};function ef(e,t){return e==t?e:(e.constructor!=t.constructor&&(bd=!0),t)}Ed.prototype.size=1;var tf=R.replace({}),nf=class extends Ed{constructor(e,t,n){super(e,t),this.deco=n,this.spaceAbove=0}mainBlock(e,t){return new wd(t,this.length,e+this.spaceAbove,this.height-this.spaceAbove,this.deco||0)}blockAt(e,t,n,r){return this.spaceAbove&&e<n+this.spaceAbove?new wd(r,0,n,this.spaceAbove,tf):this.mainBlock(n,r)}lineAt(e,t,n,r,i){let a=this.mainBlock(r,i);return this.spaceAbove?this.blockAt(0,n,r,i).join(a):a}forEachLine(e,t,n,r,i,a){e<=i+this.length&&t>=i&&a(this.lineAt(0,W.ByPos,n,r,i))}setMeasuredHeight(e){let t=e.heights[e.index++];t<0?(this.spaceAbove=-t,t=e.heights[e.index++]):this.spaceAbove=0,this.setHeight(t)}updateHeight(e,t=0,n=!1,r){return r&&r.from<=t&&r.more&&this.setMeasuredHeight(r),this.outdated=!1,this}toString(){return`block(${this.length})`}},rf=class e extends nf{constructor(e,t,n){super(e,t,null),this.collapsed=0,this.widgetHeight=0,this.breaks=0,this.spaceAbove=n}mainBlock(e,t){return new wd(t,this.length,e+this.spaceAbove,this.height-this.spaceAbove,this.breaks)}replace(t,n,r){let i=r[0];return r.length==1&&(i instanceof e||i instanceof af&&i.flags&4)&&Math.abs(this.length-i.length)<10?(i instanceof af?i=new e(i.length,this.height,this.spaceAbove):i.height=this.height,this.outdated||(i.outdated=!1),i):Ed.of(r)}updateHeight(e,t=0,n=!1,r){return r&&r.from<=t&&r.more?this.setMeasuredHeight(r):(n||this.outdated)&&(this.spaceAbove=0,this.setHeight(Math.max(this.widgetHeight,e.heightForLine(this.length-this.collapsed))+this.breaks*e.lineHeight)),this.outdated=!1,this}toString(){return`line(${this.length}${this.collapsed?-this.collapsed:``}${this.widgetHeight?`:`+this.widgetHeight:``})`}},af=class e extends Ed{constructor(e){super(e,0)}heightMetrics(e,t){let n=e.doc.lineAt(t).number,r=e.doc.lineAt(t+this.length).number,i=r-n+1,a,o=0;if(e.lineWrapping){let t=Math.min(this.height,e.lineHeight*i);a=t/i,this.length>i+1&&(o=(this.height-t)/(this.length-i-1))}else a=this.height/i;return{firstLine:n,lastLine:r,perLine:a,perChar:o}}blockAt(e,t,n,r){let{firstLine:i,lastLine:a,perLine:o,perChar:s}=this.heightMetrics(t,r);if(t.lineWrapping){let i=r+(e<t.lineHeight?0:Math.round(Math.max(0,Math.min(1,(e-n)/this.height))*this.length)),a=t.doc.lineAt(i),c=o+a.length*s,l=Math.max(n,e-c/2);return new wd(a.from,a.length,l,c,0)}{let r=Math.max(0,Math.min(a-i,Math.floor((e-n)/o))),{from:s,length:c}=t.doc.line(i+r);return new wd(s,c,n+o*r,o,0)}}lineAt(e,t,n,r,i){if(t==W.ByHeight)return this.blockAt(e,n,r,i);if(t==W.ByPosNoHeight){let{from:t,to:r}=n.doc.lineAt(e);return new wd(t,r-t,0,0,0)}let{firstLine:a,perLine:o,perChar:s}=this.heightMetrics(n,i),c=n.doc.lineAt(e),l=o+c.length*s,u=c.number-a,d=r+o*u+s*(c.from-i-u);return new wd(c.from,c.length,Math.max(r,Math.min(d,r+this.height-l)),l,0)}forEachLine(e,t,n,r,i,a){e=Math.max(e,i),t=Math.min(t,i+this.length);let{firstLine:o,perLine:s,perChar:c}=this.heightMetrics(n,i);for(let l=e,u=r;l<=t;){let t=n.doc.lineAt(l);if(l==e){let n=t.number-o;u+=s*n+c*(e-i-n)}let r=s+c*t.length;a(new wd(t.from,t.length,u,r,0)),u+=r,l=t.to+1}}replace(t,n,r){let i=this.length-n;if(i>0){let t=r[r.length-1];t instanceof e?r[r.length-1]=new e(t.length+i):r.push(null,new e(i-1))}if(t>0){let n=r[0];n instanceof e?r[0]=new e(t+n.length):r.unshift(new e(t-1),null)}return Ed.of(r)}decomposeLeft(t,n){n.push(new e(t-1),null)}decomposeRight(t,n){n.push(null,new e(this.length-t-1))}updateHeight(t,n=0,r=!1,i){let a=n+this.length;if(i&&i.from<=n+this.length&&i.more){let r=[],o=Math.max(n,i.from),s=-1;for(i.from>n&&r.push(new e(i.from-n-1).updateHeight(t,n));o<=a&&i.more;){let e=t.doc.lineAt(o).length;r.length&&r.push(null);let n=i.heights[i.index++],a=0;n<0&&(a=-n,n=i.heights[i.index++]),s==-1?s=n:Math.abs(n-s)>=Td&&(s=-2);let c=new rf(e,n,a);c.outdated=!1,r.push(c),o+=e+1}o<=a&&r.push(null,new e(a-o).updateHeight(t,o));let c=Ed.of(r);return(s<0||Math.abs(c.height-this.height)>=Td||Math.abs(s-this.heightMetrics(t,n).perLine)>=Td)&&(bd=!0),ef(this,c)}return(r||this.outdated)&&(this.setHeight(t.heightForGap(n,n+this.length)),this.outdated=!1),this}toString(){return`gap(${this.length})`}},of=class extends Ed{constructor(e,t,n){super(e.length+ +!!t+n.length,e.height+n.height,+!!t|(e.outdated||n.outdated?2:0)),this.left=e,this.right=n,this.size=e.size+n.size}get break(){return this.flags&1}blockAt(e,t,n,r){let i=n+this.left.height;return e<i?this.left.blockAt(e,t,n,r):this.right.blockAt(e,t,i,r+this.left.length+this.break)}lineAt(e,t,n,r,i){let a=r+this.left.height,o=i+this.left.length+this.break,s=t==W.ByHeight?e<a:e<o,c=s?this.left.lineAt(e,t,n,r,i):this.right.lineAt(e,t,n,a,o);if(this.break||(s?c.to<o:c.from>o))return c;let l=t==W.ByPosNoHeight?W.ByPosNoHeight:W.ByPos;return s?c.join(this.right.lineAt(o,l,n,a,o)):this.left.lineAt(o,l,n,r,i).join(c)}forEachLine(e,t,n,r,i,a){let o=r+this.left.height,s=i+this.left.length+this.break;if(this.break)e<s&&this.left.forEachLine(e,t,n,r,i,a),t>=s&&this.right.forEachLine(e,t,n,o,s,a);else{let c=this.lineAt(s,W.ByPos,n,r,i);e<c.from&&this.left.forEachLine(e,Math.min(t,c.from-1),n,r,i,a),c.to>=e&&c.from<=t&&a(c),t>c.to&&this.right.forEachLine(Math.max(e,c.to+1),t,n,o,s,a)}}replace(e,t,n){let r=this.left.length+this.break;if(t<r)return this.balanced(this.left.replace(e,t,n),this.right);if(e>this.left.length)return this.balanced(this.left,this.right.replace(e-r,t-r,n));let i=[];e>0&&this.decomposeLeft(e,i);let a=i.length;for(let e of n)i.push(e);if(e>0&&sf(i,a-1),t<this.length){let e=i.length;this.decomposeRight(t,i),sf(i,e)}return Ed.of(i)}decomposeLeft(e,t){let n=this.left.length;if(e<=n)return this.left.decomposeLeft(e,t);t.push(this.left),this.break&&(n++,e>=n&&t.push(null)),e>n&&this.right.decomposeLeft(e-n,t)}decomposeRight(e,t){let n=this.left.length,r=n+this.break;if(e>=r)return this.right.decomposeRight(e-r,t);e<n&&this.left.decomposeRight(e,t),this.break&&e<r&&t.push(null),t.push(this.right)}balanced(e,t){return e.size>2*t.size||t.size>2*e.size?Ed.of(this.break?[e,null,t]:[e,t]):(this.left=ef(this.left,e),this.right=ef(this.right,t),this.setHeight(e.height+t.height),this.outdated=e.outdated||t.outdated,this.size=e.size+t.size,this.length=e.length+this.break+t.length,this)}updateHeight(e,t=0,n=!1,r){let{left:i,right:a}=this,o=t+i.length+this.break,s=null;return r&&r.from<=t+i.length&&r.more?s=i=i.updateHeight(e,t,n,r):i.updateHeight(e,t,n),r&&r.from<=o+a.length&&r.more?s=a=a.updateHeight(e,o,n,r):a.updateHeight(e,o,n),s?this.balanced(i,a):(this.height=this.left.height+this.right.height,this.outdated=!1,this)}toString(){return this.left+(this.break?` `:`-`)+this.right}};function sf(e,t){let n,r;e[t]==null&&(n=e[t-1])instanceof af&&(r=e[t+1])instanceof af&&e.splice(t-1,3,new af(n.length+1+r.length))}var cf=5,lf=class e{constructor(e,t){this.pos=e,this.oracle=t,this.nodes=[],this.lineStart=-1,this.lineEnd=-1,this.covering=null,this.writtenTo=e}get isCovered(){return this.covering&&this.nodes[this.nodes.length-1]==this.covering}span(e,t){if(this.lineStart>-1){let e=Math.min(t,this.lineEnd),n=this.nodes[this.nodes.length-1];n instanceof rf?n.length+=e-this.pos:(e>this.pos||!this.isCovered)&&this.nodes.push(new rf(e-this.pos,-1,0)),this.writtenTo=e,t>e&&(this.nodes.push(null),this.writtenTo++,this.lineStart=-1)}this.pos=t}point(e,t,n){if(e<t||n.heightRelevant){let r=n.widget?n.widget.estimatedHeight:0,i=n.widget?n.widget.lineBreaks:0;r<0&&(r=this.oracle.lineHeight);let a=t-e;n.block?this.addBlock(new nf(a,r,n)):(a||i||r>=cf)&&this.addLineDeco(r,i,a)}else t>e&&this.span(e,t);this.lineEnd>-1&&this.lineEnd<this.pos&&(this.lineEnd=this.oracle.doc.lineAt(this.pos).to)}enterLine(){if(this.lineStart>-1)return;let{from:e,to:t}=this.oracle.doc.lineAt(this.pos);this.lineStart=e,this.lineEnd=t,this.writtenTo<e&&((this.writtenTo<e-1||this.nodes[this.nodes.length-1]==null)&&this.nodes.push(this.blankContent(this.writtenTo,e-1)),this.nodes.push(null)),this.pos>e&&this.nodes.push(new rf(this.pos-e,-1,0)),this.writtenTo=this.pos}blankContent(e,t){let n=new af(t-e);return this.oracle.doc.lineAt(e).to==t&&(n.flags|=4),n}ensureLine(){this.enterLine();let e=this.nodes.length?this.nodes[this.nodes.length-1]:null;if(e instanceof rf)return e;let t=new rf(0,-1,0);return this.nodes.push(t),t}addBlock(e){this.enterLine();let t=e.deco;t&&t.startSide>0&&!this.isCovered&&this.ensureLine(),this.nodes.push(e),this.writtenTo=this.pos+=e.length,t&&t.endSide>0&&(this.covering=e)}addLineDeco(e,t,n){let r=this.ensureLine();r.length+=n,r.collapsed+=n,r.widgetHeight=Math.max(r.widgetHeight,e),r.breaks+=t,this.writtenTo=this.pos+=n}finish(e){let t=this.nodes.length==0?null:this.nodes[this.nodes.length-1];this.lineStart>-1&&!(t instanceof rf)&&!this.isCovered?this.nodes.push(new rf(0,-1,0)):(this.writtenTo<this.pos||t==null)&&this.nodes.push(this.blankContent(this.writtenTo,this.pos));let n=e;for(let e of this.nodes)e instanceof rf&&e.updateHeight(this.oracle,n),n+=e?e.length:1;return this.nodes}static build(t,n,r,i){let a=new e(r,t);return N.spans(n,r,i,a,0),a.finish(r)}};function uf(e,t,n){let r=new df;return N.compare(e,t,n,r,0),r.changes}var df=class{constructor(){this.changes=[]}compareRange(){}comparePoint(e,t,n,r){(e<t||n&&n.heightRelevant||r&&r.heightRelevant)&&mi(e,t,this.changes,5)}};function ff(e,t){let n=e.getBoundingClientRect(),r=e.ownerDocument,i=r.defaultView||window,a=Math.max(0,n.left),o=Math.min(i.innerWidth,n.right),s=Math.max(0,n.top),c=Math.min(i.innerHeight,n.bottom);for(let t=e.parentNode;t&&t!=r.body;)if(z(t)){let n=window.getComputedStyle(t);if((t.scrollHeight>t.clientHeight||t.scrollWidth>t.clientWidth)&&n.overflow!=`visible`){let n=t.getBoundingClientRect();a=Math.max(a,n.left),o=Math.min(o,n.right),s=Math.max(s,n.top),c=Math.min(t==e.parentNode?i.innerHeight:c,n.bottom)}t=n.position==`absolute`||n.position==`fixed`?t.offsetParent:t.parentNode}else if(t.nodeType==11)t=t.host;else break;return{left:a-n.left,right:Math.max(a,o)-n.left,top:s-(n.top+t),bottom:Math.max(s,c)-(n.top+t)}}function pf(e){let t=e.getBoundingClientRect(),n=e.ownerDocument.defaultView||window;return t.left<n.innerWidth&&t.right>0&&t.top<n.innerHeight&&t.bottom>0}function mf(e,t){let n=e.getBoundingClientRect();return{left:0,right:n.right-n.left,top:t,bottom:n.bottom-(n.top+t)}}var hf=class{constructor(e,t,n,r){this.from=e,this.to=t,this.size=n,this.displaySize=r}static same(e,t){if(e.length!=t.length)return!1;for(let n=0;n<e.length;n++){let r=e[n],i=t[n];if(r.from!=i.from||r.to!=i.to||r.size!=i.size)return!1}return!0}draw(e,t){return R.replace({widget:new gf(this.displaySize*(t?e.scaleY:e.scaleX),t)}).range(this.from,this.to)}},gf=class extends ci{constructor(e,t){super(),this.size=e,this.vertical=t}eq(e){return e.size==this.size&&e.vertical==this.vertical}toDOM(){let e=document.createElement(`div`);return this.vertical?e.style.height=this.size+`px`:(e.style.width=this.size+`px`,e.style.height=`2px`,e.style.display=`inline-block`),e}get estimatedHeight(){return this.vertical?this.size:-1}},_f=class{constructor(e,t){this.view=e,this.state=t,this.pixelViewport={left:0,right:window.innerWidth,top:0,bottom:0},this.inView=!0,this.paddingTop=0,this.paddingBottom=0,this.contentDOMWidth=0,this.contentDOMHeight=0,this.editorHeight=0,this.editorWidth=0,this.scaleX=1,this.scaleY=1,this.scrollOffset=0,this.scrolledToBottom=!1,this.scrollAnchorPos=0,this.scrollAnchorHeight=-1,this.scaler=Cf,this.scrollTarget=null,this.printing=!1,this.mustMeasureContent=!0,this.defaultTextDirection=B.LTR,this.visibleRanges=[],this.mustEnforceCursorAssoc=!1;let n=t.facet(ls).some(e=>typeof e!=`function`&&e.class==`cm-lineWrapping`);this.heightOracle=new Sd(n),this.stateDeco=wf(t),this.heightMap=Ed.empty().applyChanges(this.stateDeco,w.empty,this.heightOracle.setDoc(t.doc),[new xs(0,0,0,t.doc.length)]);for(let e=0;e<2&&(this.viewport=this.getViewport(0,null),this.updateForViewport());e++);this.updateViewportLines(),this.lineGaps=this.ensureLineGaps([]),this.lineGapDeco=R.set(this.lineGaps.map(e=>e.draw(this,n))),this.scrollParent=e.scrollDOM,this.computeVisibleRanges()}updateForViewport(){let e=[this.viewport],{main:t}=this.state.selection;for(let n=0;n<=1;n++){let r=n?t.head:t.anchor;if(!e.some(({from:e,to:t})=>r>=e&&r<=t)){let{from:t,to:n}=this.lineBlockAt(r);e.push(new vf(t,n))}}return this.viewports=e.sort((e,t)=>e.from-t.from),this.updateScaler()}updateScaler(){let e=this.scaler;return this.scaler=this.heightMap.height<=7e6?Cf:Tf.get(this.heightOracle,this.heightMap,this.viewports),e.eq(this.scaler)?0:2}updateViewportLines(){this.viewportLines=[],this.heightMap.forEachLine(this.viewport.from,this.viewport.to,this.heightOracle.setDoc(this.state.doc),0,0,e=>{this.viewportLines.push(Ef(e,this.scaler))})}update(e,t=null){this.state=e.state;let n=this.stateDeco;this.stateDeco=wf(this.state);let r=e.changedRanges,i=xs.extendWithRanges(r,uf(n,this.stateDeco,e?e.changes:he.empty(this.state.doc.length))),a=this.heightMap.height,o=this.scrolledToBottom?null:this.scrollAnchorAt(this.scrollOffset);xd(),this.heightMap=this.heightMap.applyChanges(this.stateDeco,e.startState.doc,this.heightOracle.setDoc(this.state.doc),i),(this.heightMap.height!=a||bd)&&(e.flags|=2),o?(this.scrollAnchorPos=e.changes.mapPos(o.from,-1),this.scrollAnchorHeight=o.top):(this.scrollAnchorPos=-1,this.scrollAnchorHeight=a);let s=i.length?this.mapViewport(this.viewport,e.changes):this.viewport;(t&&(t.range.head<s.from||t.range.head>s.to)||!this.viewportIsAppropriate(s))&&(s=this.getViewport(0,t));let c=s.from!=this.viewport.from||s.to!=this.viewport.to;this.viewport=s,e.flags|=this.updateForViewport(),(c||!e.changes.empty||e.flags&2)&&this.updateViewportLines(),(this.lineGaps.length||this.viewport.to-this.viewport.from>4e3)&&this.updateLineGaps(this.ensureLineGaps(this.mapLineGaps(this.lineGaps,e.changes))),e.flags|=this.computeVisibleRanges(e.changes),t&&(this.scrollTarget=t),!this.mustEnforceCursorAssoc&&(e.selectionSet||e.focusChanged)&&e.view.lineWrapping&&e.state.selection.main.empty&&e.state.selection.main.assoc&&!e.state.facet(wo)&&(this.mustEnforceCursorAssoc=!0)}measure(){let{view:e}=this,t=e.contentDOM,n=window.getComputedStyle(t),r=this.heightOracle,i=n.whiteSpace;this.defaultTextDirection=n.direction==`rtl`?B.RTL:B.LTR;let a=this.heightOracle.mustRefreshForWrapping(i)||this.mustMeasureContent===`refresh`,o=t.getBoundingClientRect(),s=a||this.mustMeasureContent||this.contentDOMHeight!=o.height;this.contentDOMHeight=o.height,this.mustMeasureContent=!1;let c=0,l=0;if(o.width&&o.height){let{scaleX:e,scaleY:n}=na(t,o);(e>.005&&Math.abs(this.scaleX-e)>.005||n>.005&&Math.abs(this.scaleY-n)>.005)&&(this.scaleX=e,this.scaleY=n,c|=16,a=s=!0)}let u=(parseInt(n.paddingTop)||0)*this.scaleY,d=(parseInt(n.paddingBottom)||0)*this.scaleY;(this.paddingTop!=u||this.paddingBottom!=d)&&(this.paddingTop=u,this.paddingBottom=d,c|=18),this.editorWidth!=e.scrollDOM.clientWidth&&(r.lineWrapping&&(s=!0),this.editorWidth=e.scrollDOM.clientWidth,c|=16);let f=ia(this.view.contentDOM,!1).y;f!=this.scrollParent&&(this.scrollParent=f,this.scrollAnchorHeight=-1,this.scrollOffset=0);let p=this.getScrollOffset();this.scrollOffset!=p&&(this.scrollAnchorHeight=-1,this.scrollOffset=p),this.scrolledToBottom=ha(this.scrollParent||e.win);let m=(this.printing?mf:ff)(t,this.paddingTop),h=m.top-this.pixelViewport.top,g=m.bottom-this.pixelViewport.bottom;this.pixelViewport=m;let _=this.pixelViewport.bottom>this.pixelViewport.top&&this.pixelViewport.right>this.pixelViewport.left;if(_!=this.inView&&(this.inView=_,_&&(s=!0)),!this.inView&&!this.scrollTarget&&!pf(e.dom))return 0;let v=o.width,y=this.contentDOMWidth;if((y!=v||this.editorHeight!=e.scrollDOM.clientHeight)&&(this.contentDOMWidth=o.width,this.editorHeight=e.scrollDOM.clientHeight,c|=16),s){let t=e.docView.measureVisibleLineHeights(this.viewport);if(r.mustRefreshForHeights(t)&&(a=!0),a||r.lineWrapping&&Math.abs(v-y)>r.charWidth){let{lineHeight:n,charWidth:o,textHeight:s}=e.docView.measureTextSize();(a=n>0&&r.refresh(i,n,o,s,Math.max(5,v/o),t))&&(e.docView.minWidth=0,c|=16)}h>0&&g>0?l=Math.max(h,g):h<0&&g<0&&(l=Math.min(h,g)),xd();for(let n of this.viewports){let i=n.from==this.viewport.from?t:e.docView.measureVisibleLineHeights(n);this.heightMap=(a?Ed.empty().applyChanges(this.stateDeco,w.empty,this.heightOracle,[new xs(0,0,0,e.state.doc.length)]):this.heightMap).updateHeight(r,0,a,new Cd(n.from,i))}bd&&(c|=2)}let b=!this.viewportIsAppropriate(this.viewport,l)||this.scrollTarget&&(this.scrollTarget.range.head<this.viewport.from||this.scrollTarget.range.head>this.viewport.to);return b&&(c&2&&(c|=this.updateScaler()),this.viewport=this.getViewport(l,this.scrollTarget),c|=this.updateForViewport()),(c&2||b)&&this.updateViewportLines(),(this.lineGaps.length||this.viewport.to-this.viewport.from>4e3)&&this.updateLineGaps(this.ensureLineGaps(a?[]:this.lineGaps,e)),c|=this.computeVisibleRanges(),this.mustEnforceCursorAssoc&&this.view.hasFocus&&(this.mustEnforceCursorAssoc=!1,e.docView.enforceCursorAssoc()),c}setMustMeasure(){this.mustMeasureContent||=!0}get visibleTop(){return this.scaler.fromDOM(this.pixelViewport.top)}get visibleBottom(){return this.scaler.fromDOM(this.pixelViewport.bottom)}getViewport(e,t){let n=.5-Math.max(-.5,Math.min(.5,e/1e3/2)),r=this.heightMap,i=this.heightOracle,{visibleTop:a,visibleBottom:o}=this,s=new vf(r.lineAt(a-n*1e3,W.ByHeight,i,0,0).from,r.lineAt(o+(1-n)*1e3,W.ByHeight,i,0,0).to);if(t){let{head:e}=t.range;if(e<s.from||e>s.to){let n=Math.min(this.editorHeight,this.pixelViewport.bottom-this.pixelViewport.top),a=r.lineAt(e,W.ByPos,i,0,0),o;o=t.y==`center`?(a.top+a.bottom)/2-n/2:t.y==`start`||t.y==`nearest`&&e<s.from?a.top:a.bottom-n,s=new vf(r.lineAt(o-500,W.ByHeight,i,0,0).from,r.lineAt(o+n+500,W.ByHeight,i,0,0).to)}}return s}mapViewport(e,t){let n=t.mapPos(e.from,-1),r=t.mapPos(e.to,1);return new vf(this.heightMap.lineAt(n,W.ByPos,this.heightOracle,0,0).from,this.heightMap.lineAt(r,W.ByPos,this.heightOracle,0,0).to)}viewportIsAppropriate({from:e,to:t},n=0){if(!this.inView)return!0;let{top:r}=this.heightMap.lineAt(e,W.ByPos,this.heightOracle,0,0),{bottom:i}=this.heightMap.lineAt(t,W.ByPos,this.heightOracle,0,0),{visibleTop:a,visibleBottom:o}=this;return(e==0||r<=a-Math.max(10,Math.min(-n,250)))&&(t==this.state.doc.length||i>=o+Math.max(10,Math.min(n,250)))&&r>a-2e3&&i<o+2e3}mapLineGaps(e,t){if(!e.length||t.empty)return e;let n=[];for(let r of e)t.touchesRange(r.from,r.to)||n.push(new hf(t.mapPos(r.from),t.mapPos(r.to),r.size,r.displaySize));return n}ensureLineGaps(e,t){let n=this.heightOracle.lineWrapping,r=n?1e4:2e3,i=r>>1,a=r<<1;if(this.defaultTextDirection!=B.LTR&&!n)return[];let o=[],s=(r,a,c,l)=>{if(a-r<i)return;let u=this.state.selection.main,d=[u.from];u.empty||d.push(u.to);for(let e of d)if(e>r&&e<a){s(r,e-10,c,l),s(e+10,a,c,l);return}let f=Sf(e,e=>e.from>=c.from&&e.to<=c.to&&Math.abs(e.from-r)<i&&Math.abs(e.to-a)<i&&!d.some(t=>e.from<t&&e.to>t));if(!f){if(a<c.to&&t&&n&&t.visibleRanges.some(e=>e.from<=a&&e.to>=a)){let e=t.moveToLineBoundary(O.cursor(a),!1,!0).head;e>r&&(a=e)}let i=this.gapSize(c,r,a,l,e);f=new hf(r,a,i,n||i<2e6?i:2e6)}o.push(f)},c=t=>{if(t.length<a||t.type!=L.Text)return;let i=yf(t.from,t.to,this.stateDeco);if(i.total<a)return;let o=this.scrollTarget?this.scrollTarget.range.head:null,c,l;if(n){let e=r/this.heightOracle.lineLength*this.heightOracle.lineHeight,n,a;if(o!=null){let r=xf(i,o),s=((this.visibleBottom-this.visibleTop)/2+e)/t.height;n=r-s,a=r+s}else n=(this.visibleTop-t.top-e)/t.height,a=(this.visibleBottom-t.top+e)/t.height;c=bf(i,n),l=bf(i,a)}else{let n=i.total*this.heightOracle.charWidth,a=r*this.heightOracle.charWidth,s=0;if(n>2e6)for(let n of e)n.from>=t.from&&n.from<t.to&&n.size!=n.displaySize&&n.from*this.heightOracle.charWidth+s<this.pixelViewport.left&&(s=n.size-n.displaySize);let u=this.pixelViewport.left+s,d=this.pixelViewport.right+s,f,p;if(o!=null){let e=xf(i,o),t=((d-u)/2+a)/n;f=e-t,p=e+t}else f=(u-a)/n,p=(d+a)/n;c=bf(i,f),l=bf(i,p)}c>t.from&&s(t.from,c,t,i),l<t.to&&s(l,t.to,t,i)};for(let e of this.viewportLines)Array.isArray(e.type)?e.type.forEach(c):c(e);return o}gapSize(e,t,n,r,i){let a=xf(r,n)-xf(r,t);if(this.heightOracle.lineWrapping){let{height:t,length:n}=e;for(let r of i)r.from>=e.from&&r.to<=e.to&&(t-=r.size,n-=r.to-r.from);return t/n*e.length*a}return r.total*this.heightOracle.charWidth*a}updateLineGaps(e){hf.same(e,this.lineGaps)||(this.lineGaps=e,this.lineGapDeco=R.set(e.map(e=>e.draw(this,this.heightOracle.lineWrapping))))}computeVisibleRanges(e){let t=this.stateDeco;this.lineGaps.length&&(t=t.concat(this.lineGapDeco));let n=[];N.spans(t,this.viewport.from,this.viewport.to,{span(e,t){n.push({from:e,to:t})},point(){}},20);let r=0;if(n.length!=this.visibleRanges.length)r=12;else for(let t=0;t<n.length&&!(r&8);t++){let i=this.visibleRanges[t],a=n[t];(i.from!=a.from||i.to!=a.to)&&(r|=4,e&&e.mapPos(i.from,-1)==a.from&&e.mapPos(i.to,1)==a.to||(r|=8))}return this.visibleRanges=n,r}lineBlockAt(e){return e>=this.viewport.from&&e<=this.viewport.to&&this.viewportLines.find(t=>t.from<=e&&t.to>=e)||Ef(this.heightMap.lineAt(e,W.ByPos,this.heightOracle,0,0),this.scaler)}lineBlockAtHeight(e){return e>=this.viewportLines[0].top&&e<=this.viewportLines[this.viewportLines.length-1].bottom&&this.viewportLines.find(t=>t.top<=e&&t.bottom>=e)||Ef(this.heightMap.lineAt(this.scaler.fromDOM(e),W.ByHeight,this.heightOracle,0,0),this.scaler)}getScrollOffset(){return this.scrollParent==this.view.scrollDOM?this.scrollParent.scrollTop*this.scaleY:(this.scrollParent?this.scrollParent.getBoundingClientRect().top:0)-this.view.contentDOM.getBoundingClientRect().top}scrollAnchorAt(e){let t=this.lineBlockAtHeight(e+12-this.paddingTop);return t.from>=this.viewport.from||this.viewportLines[0].top-e>200?t:this.viewportLines[0]}elementAtHeight(e){return Ef(this.heightMap.blockAt(this.scaler.fromDOM(e),this.heightOracle,0,0),this.scaler)}get docHeight(){return this.scaler.toDOM(this.heightMap.height)}get contentHeight(){return this.docHeight+this.paddingTop+this.paddingBottom}},vf=class{constructor(e,t){this.from=e,this.to=t}};function yf(e,t,n){let r=[],i=e,a=0;return N.spans(n,e,t,{span(){},point(e,t){e>i&&(r.push({from:i,to:e}),a+=e-i),i=t}},20),i<t&&(r.push({from:i,to:t}),a+=t-i),{total:a,ranges:r}}function bf({total:e,ranges:t},n){if(n<=0)return t[0].from;if(n>=1)return t[t.length-1].to;let r=Math.floor(e*n);for(let e=0;;e++){let{from:n,to:i}=t[e],a=i-n;if(r<=a)return n+r;r-=a}}function xf(e,t){let n=0;for(let{from:r,to:i}of e.ranges){if(t<=i){n+=t-r;break}n+=i-r}return n/e.total}function Sf(e,t){for(let n of e)if(t(n))return n}var Cf={toDOM(e){return e},fromDOM(e){return e},scale:1,eq(e){return e==this}};function wf(e){let t=e.facet(us).filter(e=>typeof e!=`function`),n=e.facet(fs).filter(e=>typeof e!=`function`);return n.length&&t.push(N.join(n)),t}var Tf=class e{constructor(e,t){this.scale=e,this.viewports=t}static get(t,n,r){let i=0,a=0,o=0,s=r.map(({from:e,to:r})=>{let a=n.lineAt(e,W.ByPos,t,0,0).top,o=n.lineAt(r,W.ByPos,t,0,0).bottom;return i+=o-a,{from:e,to:r,top:a,bottom:o,domTop:0,domBottom:0}});if(n.height-i<10)return Cf;let c=(7e6-i)/(n.height-i);for(let e of s)e.domTop=o+(e.top-a)*c,o=e.domBottom=e.domTop+(e.bottom-e.top),a=e.bottom;return new e(c,s)}toDOM(e){for(let t=0,n=0,r=0;;t++){let i=t<this.viewports.length?this.viewports[t]:null;if(!i||e<i.top)return r+(e-n)*this.scale;if(e<=i.bottom)return i.domTop+(e-i.top);n=i.bottom,r=i.domBottom}}fromDOM(e){for(let t=0,n=0,r=0;;t++){let i=t<this.viewports.length?this.viewports[t]:null;if(!i||e<i.domTop)return n+(e-r)/this.scale;if(e<=i.domBottom)return i.top+(e-i.domTop);n=i.bottom,r=i.domBottom}}eq(t){return t instanceof e&&this.scale==t.scale&&this.viewports.length==t.viewports.length&&this.viewports.every((e,n)=>e.from==t.viewports[n].from&&e.to==t.viewports[n].to)}};function Ef(e,t){if(t.scale==1)return e;let n=t.toDOM(e.top),r=t.toDOM(e.bottom);return new wd(e.from,e.length,n,r-n,Array.isArray(e._content)?e._content.map(e=>Ef(e,t)):e._content)}var ep=k.define({combine:e=>e.join(` `)}),tp=k.define({combine:e=>e.indexOf(!0)>-1}),np=lr.newName(),rp=lr.newName(),ip=lr.newName(),ap={"&light":`.`+rp,"&dark":`.`+ip};function op(e,t,n){return new lr(t,{finish(t){return/&/.test(t)?t.replace(/&\w*/,t=>{if(t==`&`)return e;if(!n||!n[t])throw RangeError(`Unsupported selector: ${t}`);return n[t]}):e+` `+t}})}var sp=op(`.`+np,{"&":{position:`relative !important`,boxSizing:`border-box`,"&.cm-focused":{outline:`1px dotted #212121`},display:`flex !important`,flexDirection:`column`},".cm-scroller":{display:`flex !important`,alignItems:`flex-start !important`,fontFamily:`monospace`,lineHeight:1.4,height:`100%`,overflowX:`auto`,position:`relative`,zIndex:0,overflowAnchor:`none`,"--scroll-offset":``,"& > *":{transform:`translateY(var(--scroll-offset))`}},".cm-content":{margin:0,flexGrow:2,flexShrink:0,display:`block`,whiteSpace:`pre`,wordWrap:`normal`,boxSizing:`border-box`,minHeight:`100%`,padding:`4px 0`,outline:`none`,"&[contenteditable=true]":{WebkitUserModify:`read-write-plaintext-only`}},".cm-lineWrapping":{whiteSpace_fallback:`pre-wrap`,whiteSpace:`break-spaces`,wordBreak:`break-word`,overflowWrap:`anywhere`,flexShrink:1},"&light .cm-content":{caretColor:`black`},"&dark .cm-content":{caretColor:`white`},".cm-line":{display:`block`,padding:`0 2px 0 6px`},".cm-wrapper-partial-top":{borderTopWidth:`0 !important`,paddingTop:`0 !important`},".cm-wrapper-partial-bottom":{borderBottomWidth:`0 !important`,paddingBottom:`0 !important`},".cm-layer":{userSelect:`none`,position:`absolute`,left:0,top:0,contain:`size style`,"& > *":{position:`absolute`}},"&light .cm-selectionBackground":{background:`#d9d9d9`},"&dark .cm-selectionBackground":{background:`#222`},"&light.cm-focused > .cm-scroller > .cm-selectionLayer .cm-selectionBackground":{background:`#d7d4f0`},"&dark.cm-focused > .cm-scroller > .cm-selectionLayer .cm-selectionBackground":{background:`#233`},".cm-cursorLayer":{pointerEvents:`none`},"&.cm-focused > .cm-scroller > .cm-cursorLayer":{animation:`steps(1) cm-blink 1.2s infinite`},"@keyframes cm-blink":{"0%":{},"50%":{opacity:0},"100%":{}},"@keyframes cm-blink2":{"0%":{},"50%":{opacity:0},"100%":{}},".cm-cursor, .cm-dropCursor":{borderLeft:`1.2px solid black`,marginLeft:`-0.6px`,pointerEvents:`none`},".cm-cursor":{display:`none`},"&dark .cm-cursor":{borderLeftColor:`#ddd`},".cm-selectionHandle":{backgroundColor:`currentColor`,width:`1.5px`,display:`none`},".cm-selectionHandle-start::before, .cm-selectionHandle-end::before":{content:`""`,backgroundColor:`inherit`,borderRadius:`50%`,width:`8px`,height:`8px`,position:`absolute`,left:`-3.25px`},".cm-selectionHandle-start::before":{top:`-8px`},".cm-selectionHandle-end::before":{bottom:`-8px`},".cm-dropCursor":{position:`absolute`},"&.cm-focused > .cm-scroller > .cm-cursorLayer .cm-cursor":{display:`block`},"&.cm-focused > .cm-scroller > .cm-selectionLayer .cm-selectionHandle":{display:`block`},".cm-iso":{unicodeBidi:`isolate`},".cm-announced":{position:`fixed`,top:`-10000px`},"@media print":{".cm-announced":{display:`none`}},"&light .cm-activeLine":{backgroundColor:`#cceeff44`},"&dark .cm-activeLine":{backgroundColor:`#99eeff33`},"&light .cm-specialChar":{color:`red`},"&dark .cm-specialChar":{color:`#f78`},".cm-gutters":{flexShrink:0,display:`flex`,height:`100%`,boxSizing:`border-box`,zIndex:200},".cm-gutters-before":{insetInlineStart:0},".cm-gutters-after":{insetInlineEnd:0},"&light .cm-gutters":{backgroundColor:`#f5f5f5`,color:`#6c6c6c`,border:`0px solid #ddd`,"&.cm-gutters-before":{borderRightWidth:`1px`},"&.cm-gutters-after":{borderLeftWidth:`1px`}},"&dark .cm-gutters":{backgroundColor:`#333338`,color:`#ccc`},".cm-gutter":{display:`flex !important`,flexDirection:`column`,flexShrink:0,boxSizing:`border-box`,minHeight:`100%`,overflow:`hidden`},".cm-gutterElement":{boxSizing:`border-box`},".cm-lineNumbers .cm-gutterElement":{padding:`0 3px 0 5px`,minWidth:`20px`,textAlign:`right`,whiteSpace:`nowrap`},"&light .cm-activeLineGutter":{backgroundColor:`#e2f2ff`},"&dark .cm-activeLineGutter":{backgroundColor:`#222227`},".cm-panels":{boxSizing:`border-box`,position:`sticky`,left:0,right:0,zIndex:300},"&light .cm-panels":{backgroundColor:`#f5f5f5`,color:`black`},".cm-panels-top":{top:`0`},".cm-panels-bottom":{bottom:`0`},"&light .cm-panels-top":{borderBottom:`1px solid #ddd`},"&light .cm-panels-bottom":{borderTop:`1px solid #ddd`},"&dark .cm-panels":{backgroundColor:`#333338`,color:`white`},".cm-dialog":{padding:`2px 19px 4px 6px`,position:`relative`,"& label":{fontSize:`80%`}},".cm-dialog-close":{position:`absolute`,top:`3px`,right:`4px`,backgroundColor:`inherit`,border:`none`,font:`inherit`,fontSize:`14px`,padding:`0`},".cm-tab":{display:`inline-block`,overflow:`hidden`,verticalAlign:`bottom`},".cm-widgetBuffer":{verticalAlign:`baseline`,height:`1em`,width:0,display:`inline`},".cm-placeholder":{color:`#888`,display:`inline-block`,verticalAlign:`top`,userSelect:`none`},".cm-highlightSpace":{background:`radial-gradient(circle at 50% 55%, #aaa 20%, transparent 0) no-repeat`,backgroundSize:`.4em`,backgroundPosition:`calc(min(50%, 0px)) center`},".cm-highlightTab":{backgroundImage:`url('data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" width="200" height="20"><path stroke="%23888" stroke-width="1" fill="none" d="M1 10H196L190 5M190 15L196 10M197 4L197 16"/></svg>')`,backgroundSize:`auto 100%`,backgroundPosition:`right 90%`,backgroundRepeat:`no-repeat`},".cm-trailingSpace":{backgroundColor:`#ff332255`},".cm-button":{verticalAlign:`middle`,color:`inherit`,fontSize:`70%`,padding:`.2em 1em`,borderRadius:`1px`},"&light .cm-button":{backgroundImage:`linear-gradient(#eff1f5, #d9d9df)`,border:`1px solid #888`,"&:active":{backgroundImage:`linear-gradient(#b4b4b4, #d0d3d6)`}},"&dark .cm-button":{backgroundImage:`linear-gradient(#393939, #111)`,border:`1px solid #888`,"&:active":{backgroundImage:`linear-gradient(#111, #333)`}},".cm-textfield":{verticalAlign:`middle`,color:`inherit`,fontSize:`70%`,border:`1px solid silver`,padding:`.2em .5em`},"&light .cm-textfield":{backgroundColor:`white`},"&dark .cm-textfield":{border:`1px solid #555`,backgroundColor:`inherit`}},ap),cp={childList:!0,characterData:!0,subtree:!0,attributes:!0,characterDataOldValue:!0},lp=I.ie&&I.ie_version<=11,up=class{constructor(e){this.view=e,this.active=!1,this.editContext=null,this.selectionRange=new aa,this.selectionChanged=!1,this.delayedFlush=-1,this.resizeTimeout=-1,this.queue=[],this.delayedAndroidKey=null,this.flushingAndroidKey=-1,this.lastChange=0,this.scrollTargets=[],this.intersection=null,this.resizeScroll=null,this.intersecting=!1,this.gapIntersection=null,this.gaps=[],this.printQuery=null,this.parentCheck=-1,this.dom=e.contentDOM,this.observer=new MutationObserver(t=>{for(let e of t)this.queue.push(e);(I.ie&&I.ie_version<=11||I.ios&&e.composing)&&t.some(e=>e.type==`childList`&&e.removedNodes.length||e.type==`characterData`&&e.oldValue.length>e.target.nodeValue.length)||I.ios&&t.some(e=>e.type==`childList`&&Array.prototype.some.call(e.addedNodes,Ci))?this.flushSoon():this.flush()}),window.EditContext&&I.android&&e.constructor.EDIT_CONTEXT!==!1&&!(I.chrome&&I.chrome_version<126)&&(this.editContext=new mp(e),e.state.facet(rs)&&(e.contentDOM.editContext=this.editContext.editContext)),lp&&(this.onCharData=e=>{this.queue.push({target:e.target,type:`characterData`,oldValue:e.prevValue}),this.flushSoon()}),this.onSelectionChange=this.onSelectionChange.bind(this),this.onResize=this.onResize.bind(this),this.onPrint=this.onPrint.bind(this),this.onScroll=this.onScroll.bind(this),this.onScrollEnd=this.onScrollEnd.bind(this),window.matchMedia&&(this.printQuery=window.matchMedia(`print`)),typeof ResizeObserver==`function`&&(this.resizeScroll=new ResizeObserver(()=>{this.view.docView?.lastUpdate<Date.now()-75&&this.onResize()}),this.resizeScroll.observe(e.scrollDOM)),this.addWindowListeners(this.win=e.win),this.start(),typeof IntersectionObserver==`function`&&(this.intersection=new IntersectionObserver(e=>{this.parentCheck<0&&(this.parentCheck=setTimeout(this.listenForScroll.bind(this),1e3)),e.length>0&&e[e.length-1].intersectionRatio>0!=this.intersecting&&(this.intersecting=!this.intersecting,this.intersecting!=this.view.inView&&this.onScrollChanged(document.createEvent(`Event`)))},{threshold:[0,.001]}),this.intersection.observe(this.dom),this.gapIntersection=new IntersectionObserver(e=>{e.length>0&&e[e.length-1].intersectionRatio>0&&this.onScrollChanged(document.createEvent(`Event`))},{})),this.listenForScroll(),this.readSelectionRange()}onScrollChanged(e){this.view.inputState.runHandlers(`scroll`,e),this.intersecting&&this.view.measure()}onScroll(e){this.intersecting&&this.flush(this.pendingRecords().length>0),this.editContext&&this.view.requestMeasure(this.editContext.measureReq),this.onScrollChanged(e)}onScrollEnd(e){I.ios&&this.view.inputState.clearContentOffset()}onResize(){this.resizeTimeout<0&&(this.resizeTimeout=setTimeout(()=>{this.resizeTimeout=-1,this.view.requestMeasure()},50))}onPrint(e){(e.type!=`change`&&e.type||e.matches)&&(this.view.viewState.printing=!0,this.view.measure(),setTimeout(()=>{this.view.viewState.printing=!1,this.view.requestMeasure()},500))}updateGaps(e){if(this.gapIntersection&&(e.length!=this.gaps.length||this.gaps.some((t,n)=>t!=e[n]))){this.gapIntersection.disconnect();for(let t of e)this.gapIntersection.observe(t);this.gaps=e}}onSelectionChange(e){let t=this.selectionChanged;if(!this.readSelectionRange()||this.delayedAndroidKey)return;let{view:n}=this,r=this.selectionRange;if(n.state.facet(rs)?n.root.activeElement!=this.dom:!yi(this.dom,r))return;let i=r.anchorNode&&n.docView.tile.nearest(r.anchorNode);i&&i.isWidget()&&i.widget.ignoreEvent(e)?t||(this.selectionChanged=!1):(I.ie&&I.ie_version<=11||I.android&&I.chrome)&&!n.state.selection.main.empty&&r.focusNode&&xi(r.focusNode,r.focusOffset,r.anchorNode,r.anchorOffset)?this.flushSoon():this.flush(!1)}readSelectionRange(){let{view:e}=this,t=e.dom.isConnected?_i(e.root):null;if(!t)return!1;let n=I.safari&&e.root.nodeType==11&&e.root.activeElement==this.dom&&pp(this.view,t)||t;if(!n||this.selectionRange.eq(n))return!1;let r=yi(this.dom,n);return r&&!this.selectionChanged&&e.inputState.lastFocusTime>Date.now()-200&&e.inputState.lastTouchTime<Date.now()-300&&ma(this.dom,n)&&this.view.updateState==0?(this.view.inputState.lastFocusTime=0,e.docView.updateSelection(),!1):(this.selectionRange.setRange(n),r&&(this.selectionChanged=!0),!0)}setSelectionRange(e,t){this.selectionRange.set(e.node,e.offset,t.node,t.offset),this.selectionChanged=!1}clearSelectionRange(){this.selectionRange.set(null,0,null,0)}listenForScroll(){this.parentCheck=-1;let e=0,t=null;for(let n=this.dom;n;)if(z(n))!t&&e<this.scrollTargets.length&&this.scrollTargets[e]==n?e++:t||=this.scrollTargets.slice(0,e),t&&t.push(n),n=n.assignedSlot||n.parentNode;else if(n.nodeType==11)n=n.host;else break;if(e<this.scrollTargets.length&&!t&&(t=this.scrollTargets.slice(0,e)),t){for(let e of this.scrollTargets)e.removeEventListener(`scroll`,this.onScroll),e.removeEventListener(`scrollend`,this.onScrollEnd);for(let e of this.scrollTargets=t)e.addEventListener(`scroll`,this.onScroll),e.addEventListener(`scrollend`,this.onScrollEnd)}}ignore(e){if(!this.active)return e();try{return this.stop(),e()}finally{this.start(),this.clear()}}start(){this.active||=(this.observer.observe(this.dom,cp),lp&&this.dom.addEventListener(`DOMCharacterDataModified`,this.onCharData),!0)}stop(){this.active&&(this.active=!1,this.observer.disconnect(),lp&&this.dom.removeEventListener(`DOMCharacterDataModified`,this.onCharData))}clear(){this.processRecords(),this.queue.length=0,this.selectionChanged=!1}delayAndroidKey(e,t){if(!this.delayedAndroidKey){let e=()=>{let e=this.delayedAndroidKey;e&&(this.clearDelayedAndroidKey(),this.view.inputState.lastKeyCode=e.keyCode,this.view.inputState.lastKeyTime=Date.now(),!this.flush()&&e.force&&fa(this.dom,e.key,e.keyCode))};this.flushingAndroidKey=this.view.win.requestAnimationFrame(e)}this.delayedAndroidKey&&e!=`Enter`||(this.delayedAndroidKey={key:e,keyCode:t,force:this.lastChange<Date.now()-50||!!this.delayedAndroidKey?.force})}clearDelayedAndroidKey(){this.win.cancelAnimationFrame(this.flushingAndroidKey),this.delayedAndroidKey=null,this.flushingAndroidKey=-1}flushSoon(){this.delayedFlush<0&&(this.delayedFlush=this.view.win.requestAnimationFrame(()=>{this.delayedFlush=-1,this.flush()}))}clearDelayedFlush(){this.delayedFlush>=0&&(this.view.win.cancelAnimationFrame(this.delayedFlush),this.delayedFlush=-1)}forceFlush(){this.clearDelayedFlush(),this.flush()}pendingRecords(){for(let e of this.observer.takeRecords())this.queue.push(e);return this.queue}processRecords(){let e=this.pendingRecords();e.length&&(this.queue=[],this.view.viewState.setMustMeasure());let t=-1,n=-1,r=!1;for(let i of e){let e=this.readMutation(i);e&&(e.typeOver&&(r=!0),t==-1?{from:t,to:n}=e:(t=Math.min(e.from,t),n=Math.max(e.to,n)))}return{from:t,to:n,typeOver:r}}readChange(){let{from:e,to:t,typeOver:n}=this.processRecords(),r=this.selectionChanged&&yi(this.dom,this.selectionRange);if(e<0&&!r)return null;e>-1&&(this.lastChange=Date.now()),this.view.inputState.lastFocusTime=0,this.selectionChanged=!1;let i=new eu(this.view,e,t,n);return this.view.docView.domChanged={newSel:i.newSel?i.newSel.main:null},i}flush(e=!0){if(this.delayedFlush>=0||this.delayedAndroidKey)return!1;e&&this.readSelectionRange();let t=this.selectionChanged,n=this.readChange();if(!n)return this.view.requestMeasure(),!1;let r=this.view.state;I.android&&I.chrome&&!n.domChanged&&n.newSel&&!n.newSel.main.eq(r.selection.main)&&(n.newSel.main.from==r.selection.main.from||n.newSel.main.to==r.selection.main.to)&&this.view.inputState.scheduleAndroidSelectionEnd();let i=nu(this.view,n);return this.view.state==r&&(n.domChanged||t)&&this.view.update([]),i}readMutation(e){let t=this.view.docView.tile.nearest(e.target);if(!t||t.isWidget())return null;if(t.markDirty(e.type==`attributes`),e.type==`childList`){let n=dp(t,e.previousSibling||e.target.previousSibling,-1),r=dp(t,e.nextSibling||e.target.nextSibling,1);return{from:n?t.posAfter(n):t.posAtStart,to:r?t.posBefore(r):t.posAtEnd,typeOver:!1}}return e.type==`characterData`?{from:t.posAtStart,to:t.posAtEnd,typeOver:e.target.nodeValue==e.oldValue}:null}setWindow(e){e!=this.win&&(this.removeWindowListeners(this.win),this.win=e,this.addWindowListeners(this.win))}addWindowListeners(e){e.addEventListener(`resize`,this.onResize),this.printQuery?this.printQuery.addEventListener?this.printQuery.addEventListener(`change`,this.onPrint):this.printQuery.addListener(this.onPrint):e.addEventListener(`beforeprint`,this.onPrint),e.addEventListener(`scroll`,this.onScroll),e.addEventListener(`scrollend`,this.onScrollEnd),e.document.addEventListener(`selectionchange`,this.onSelectionChange)}removeWindowListeners(e){e.removeEventListener(`scroll`,this.onScroll),e.removeEventListener(`scrollend`,this.onScrollEnd),e.removeEventListener(`resize`,this.onResize),this.printQuery?this.printQuery.removeEventListener?this.printQuery.removeEventListener(`change`,this.onPrint):this.printQuery.removeListener(this.onPrint):e.removeEventListener(`beforeprint`,this.onPrint),e.document.removeEventListener(`selectionchange`,this.onSelectionChange)}update(e){this.editContext&&(this.editContext.update(e),e.startState.facet(rs)!=e.state.facet(rs)&&(e.view.contentDOM.editContext=e.state.facet(rs)?this.editContext.editContext:null))}destroy(){var e,t,n;this.stop(),(e=this.intersection)==null||e.disconnect(),(t=this.gapIntersection)==null||t.disconnect(),(n=this.resizeScroll)==null||n.disconnect();for(let e of this.scrollTargets)e.removeEventListener(`scroll`,this.onScroll),e.removeEventListener(`scrollend`,this.onScrollEnd);this.removeWindowListeners(this.win),clearTimeout(this.parentCheck),clearTimeout(this.resizeTimeout),this.win.cancelAnimationFrame(this.delayedFlush),this.win.cancelAnimationFrame(this.flushingAndroidKey),this.editContext&&(this.view.contentDOM.editContext=null,this.editContext.destroy())}};function dp(e,t,n){for(;t;){let r=H.get(t);if(r&&r.parent==e)return r;let i=t.parentNode;t=i==e.dom?n>0?t.nextSibling:t.previousSibling:i}return null}function fp(e,t){let n=t.startContainer,r=t.startOffset,i=t.endContainer,a=t.endOffset,o=e.docView.domAtPos(e.state.selection.main.anchor,1);return xi(o.node,o.offset,i,a)&&([n,r,i,a]=[i,a,n,r]),{anchorNode:n,anchorOffset:r,focusNode:i,focusOffset:a}}function pp(e,t){if(t.getComposedRanges){let n=t.getComposedRanges(e.root)[0];if(n)return fp(e,n)}let n=null;function r(e){e.preventDefault(),e.stopImmediatePropagation(),n=e.getTargetRanges()[0]}return e.contentDOM.addEventListener(`beforeinput`,r,!0),e.dom.ownerDocument.execCommand(`indent`),e.contentDOM.removeEventListener(`beforeinput`,r,!0),n?fp(e,n):null}var mp=class{constructor(e){this.from=0,this.to=0,this.pendingContextChange=null,this.handlers=Object.create(null),this.composing=null,this.resetRange(e.state);let t=this.editContext=new window.EditContext({text:e.state.doc.sliceString(this.from,this.to),selectionStart:this.toContextPos(Math.max(this.from,Math.min(this.to,e.state.selection.main.anchor))),selectionEnd:this.toContextPos(e.state.selection.main.head)});this.handlers.textupdate=n=>{let r=e.state.selection.main,{anchor:i,head:a}=r,o=this.toEditorPos(n.updateRangeStart),s=this.toEditorPos(n.updateRangeEnd);e.inputState.composing>=0&&!this.composing&&(this.composing={contextBase:n.updateRangeStart,editorBase:o,drifted:!1});let c=s-o>n.text.length;o==this.from&&i<this.from?o=i:s==this.to&&i>this.to&&(s=i);let l=au(e.state.sliceDoc(o,s),n.text,(c?r.from:r.to)-o,c?`end`:null);if(!l){let t=O.single(this.toEditorPos(n.selectionStart),this.toEditorPos(n.selectionEnd));cu(t,r)||e.dispatch({selection:t,userEvent:`select`});return}let u={from:l.from+o,to:l.toA+o,insert:w.of(n.text.slice(l.from,l.toB).split(`
`))};if((I.mac||I.android)&&u.from==a-1&&/^\. ?$/.test(n.text)&&e.contentDOM.getAttribute(`autocorrect`)==`off`&&(u={from:o,to:s,insert:w.of([n.text.replace(`.`,` `)])}),this.pendingContextChange=u,!e.state.readOnly){let t=this.to-this.from+(u.to-u.from+u.insert.length);ru(e,u,O.single(this.toEditorPos(n.selectionStart,t),this.toEditorPos(n.selectionEnd,t)))}this.pendingContextChange&&(this.revertPending(e.state),this.setSelection(e.state)),u.from<u.to&&!u.insert.length&&e.inputState.composing>=0&&!/[\\p{Alphabetic}\\p{Number}_]/.test(t.text.slice(Math.max(0,n.updateRangeStart-1),Math.min(t.text.length,n.updateRangeStart+1)))&&this.handlers.compositionend(n)},this.handlers.characterboundsupdate=n=>{let r=[],i=null;for(let t=this.toEditorPos(n.rangeStart),a=this.toEditorPos(n.rangeEnd);t<a;t++){let n=e.coordsForChar(t);i=n&&new DOMRect(n.left,n.top,n.right-n.left,n.bottom-n.top)||i||new DOMRect,r.push(i)}t.updateCharacterBounds(n.rangeStart,r)},this.handlers.textformatupdate=t=>{let n=[];for(let e of t.getTextFormats()){let t=e.underlineStyle,r=e.underlineThickness;if(!/none/i.test(t)&&!/none/i.test(r)){let i=this.toEditorPos(e.rangeStart),a=this.toEditorPos(e.rangeEnd);if(i<a){let e=`text-decoration: underline ${/^[a-z]/.test(t)?t+` `:t==`Dashed`?`dashed `:t==`Squiggle`?`wavy `:``}${/thin/i.test(r)?1:2}px`;n.push(R.mark({attributes:{style:e}}).range(i,a))}}}e.dispatch({effects:ts.of(R.set(n))})},this.handlers.compositionstart=()=>{e.inputState.composing<0&&(e.inputState.composing=0,e.inputState.compositionFirstChange=!0)},this.handlers.compositionend=()=>{if(e.inputState.composing=-1,e.inputState.compositionFirstChange=null,this.composing){let{drifted:t}=this.composing;this.composing=null,t&&this.reset(e.state)}};for(let e in this.handlers)t.addEventListener(e,this.handlers[e]);this.measureReq={read:e=>{let t=_i(e.root);t&&t.rangeCount&&this.editContext.updateSelectionBounds(t.getRangeAt(0).getBoundingClientRect())}}}applyEdits(e){let t=0,n=!1,r=this.pendingContextChange;return e.changes.iterChanges((i,a,o,s,c)=>{if(n)return;let l=c.length-(a-i);if(r&&a>=r.to){if(r.from==i&&r.to==a&&r.insert.eq(c)){r=this.pendingContextChange=null,t+=l,this.to+=l;return}r=null,this.revertPending(e.state)}if(i+=t,(a+=t)<=this.from)this.from+=l,this.to+=l;else if(i<this.to){if(i<this.from||a>this.to||this.to-this.from+c.length>3e4){n=!0;return}this.editContext.updateText(this.toContextPos(i),this.toContextPos(a),c.toString()),this.to+=l}t+=l}),r&&!n&&this.revertPending(e.state),!n}update(e){let t=this.pendingContextChange,n=e.startState.selection.main;this.composing&&(this.composing.drifted||!e.changes.touchesRange(n.from,n.to)&&e.transactions.some(e=>!e.isUserEvent(`input.type`)&&e.changes.touchesRange(this.from,this.to)))?(this.composing.drifted=!0,this.composing.editorBase=e.changes.mapPos(this.composing.editorBase)):!this.applyEdits(e)||!this.rangeIsValid(e.state)?(this.pendingContextChange=null,this.reset(e.state)):(e.docChanged||e.selectionSet||t)&&this.setSelection(e.state),(e.geometryChanged||e.docChanged||e.selectionSet)&&e.view.requestMeasure(this.measureReq)}resetRange(e){let{head:t}=e.selection.main;this.from=Math.max(0,t-1e4),this.to=Math.min(e.doc.length,t+1e4)}reset(e){this.resetRange(e),this.editContext.updateText(0,this.editContext.text.length,e.doc.sliceString(this.from,this.to)),this.setSelection(e)}revertPending(e){let t=this.pendingContextChange;this.pendingContextChange=null,this.editContext.updateText(this.toContextPos(t.from),this.toContextPos(t.from+t.insert.length),e.doc.sliceString(t.from,t.to))}setSelection(e){let{main:t}=e.selection,n=this.toContextPos(Math.max(this.from,Math.min(this.to,t.anchor))),r=this.toContextPos(t.head);(this.editContext.selectionStart!=n||this.editContext.selectionEnd!=r)&&this.editContext.updateSelection(n,r)}rangeIsValid(e){let{head:t}=e.selection.main;return!(this.from>0&&t-this.from<500||this.to<e.doc.length&&this.to-t<500||this.to-this.from>3e4)}toEditorPos(e,t=this.to-this.from){e=Math.min(e,t);let n=this.composing;return n&&n.drifted?n.editorBase+(e-n.contextBase):e+this.from}toContextPos(e){let t=this.composing;return t&&t.drifted?t.contextBase+(e-t.editorBase):e-this.from}destroy(){for(let e in this.handlers)this.editContext.removeEventListener(e,this.handlers[e])}},G=class e{get state(){return this.viewState.state}get viewport(){return this.viewState.viewport}get visibleRanges(){return this.viewState.visibleRanges}get inView(){return this.viewState.inView}get composing(){return!!this.inputState&&this.inputState.composing>0}get compositionStarted(){return!!this.inputState&&this.inputState.composing>=0}get root(){return this._root}get win(){return this.dom.ownerDocument.defaultView||window}constructor(e={}){this.plugins=[],this.pluginMap=new Map,this.editorAttrs={},this.contentAttrs={},this.bidiCache=[],this.destroyed=!1,this.updateState=2,this.measureScheduled=-1,this.measureRequests=[],this.clearAnnouncement=-1,this.contentDOM=document.createElement(`div`),this.scrollDOM=document.createElement(`div`),this.scrollDOM.tabIndex=-1,this.scrollDOM.className=`cm-scroller`,this.scrollDOM.appendChild(this.contentDOM),this.announceDOM=document.createElement(`div`),this.announceDOM.className=`cm-announced`,this.announceDOM.setAttribute(`aria-live`,`polite`),this.dom=document.createElement(`div`),this.dom.appendChild(this.announceDOM),this.dom.appendChild(this.scrollDOM),e.parent&&e.parent.appendChild(this.dom);let{dispatch:t}=e;this.dispatchTransactions=e.dispatchTransactions||t&&(e=>e.forEach(e=>t(e,this)))||(e=>this.update(e)),this.dispatch=this.dispatch.bind(this),this._root=e.root||pa(e.parent)||document,this.viewState=new _f(this,e.state||M.create(e)),e.scrollTo&&e.scrollTo.is(es)&&(this.viewState.scrollTarget=e.scrollTo.value.clip(this.viewState.state)),this.plugins=this.state.facet(as).map(e=>new ss(e));for(let e of this.plugins)e.update(this);this.observer=new up(this),this.inputState=new lu(this),this.inputState.ensureHandlers(this.plugins),this.docView=new Tc(this),this.mountStyles(),this.updateAttrs(),this.updateState=0,this.requestMeasure(),document.fonts?.ready&&document.fonts.ready.then(()=>{this.viewState.mustMeasureContent=`refresh`,this.requestMeasure()})}dispatch(...e){let t=e.length==1&&e[0]instanceof j?e:e.length==1&&Array.isArray(e[0])?e[0]:[this.state.update(...e)];this.dispatchTransactions(t,this)}update(t){if(this.updateState!=0)throw Error(`Calls to EditorView.update are not allowed while an update is in progress`);let n=!1,r=!1,i,a=this.state;for(let e of t){if(e.startState!=a)throw RangeError(`Trying to update state with a transaction that doesn't start from the previous state.`);a=e.state}if(this.destroyed){this.viewState.state=a;return}let o=this.hasFocus,s=0,c=null;t.some(e=>e.annotation(pd))?(this.inputState.notifiedFocused=o,s=1):o!=this.inputState.notifiedFocused&&(this.inputState.notifiedFocused=o,(c=md(a,o))||(s=1));let l=this.observer.delayedAndroidKey,u=null;if(l?(this.observer.clearDelayedAndroidKey(),u=this.observer.readChange()):this.observer.delayedFlush>-1?(this.observer.clearDelayedFlush(),u=this.observer.readChange()):this.observer.clear(),(u&&!this.state.doc.eq(a.doc)||!this.state.selection.eq(a.selection))&&(u=null),a.facet(M.phrases)!=this.state.facet(M.phrases))return this.setState(a);i=Ss.create(this,a,t),i.flags|=s;let d=this.viewState.scrollTarget;try{this.updateState=2;for(let n of t){if(d&&=d.map(n.changes),n.scrollIntoView){let{main:t}=n.state.selection,{x:r,y:i}=this.state.facet(e.cursorScrollMargin);d=new Eo(t.empty?t:O.cursor(t.head,t.head>t.anchor?-1:1),`nearest`,`nearest`,i,r)}for(let e of n.effects)e.is(es)&&(d=e.value.clip(this.state))}this.viewState.update(i,d),this.bidiCache=_p.update(this.bidiCache,i.changes),i.empty||(this.updatePlugins(i),this.inputState.update(i)),n=this.docView.update(i),this.state.facet(bs)!=this.styleModules&&this.mountStyles(),r=this.updateAttrs(),this.showAnnouncements(t),this.docView.updateSelection(n,t.some(e=>e.isUserEvent(`select.pointer`)))}finally{this.updateState=0}if(i.startState.facet(ep)!=i.state.facet(ep)&&this.viewState.setMustMeasure(),(n||r||d||this.viewState.mustEnforceCursorAssoc||this.viewState.mustMeasureContent)&&this.requestMeasure(),n&&this.docViewUpdate(),!i.empty)for(let e of this.state.facet(vo))try{e(i)}catch(e){ns(this.state,e,`update listener`)}(c||u)&&Promise.resolve().then(()=>{c&&this.state==c.startState&&this.dispatch(c),u&&!nu(this,u)&&l.force&&fa(this.contentDOM,l.key,l.keyCode)})}setState(e){var t;if(this.updateState!=0)throw Error(`Calls to EditorView.setState are not allowed while an update is in progress`);if(this.destroyed){this.viewState.state=e;return}this.updateState=2;let n=this.hasFocus;try{for(let e of this.plugins)e.destroy(this);this.measureRequests=[],this.viewState=new _f(this,e),this.plugins=e.facet(as).map(e=>new ss(e)),this.pluginMap.clear();for(let e of this.plugins)e.update(this);this.docView.destroy(),this.docView=new Tc(this),this.inputState.ensureHandlers(this.plugins),(t=this.inputState.mouseSelection)==null||t.destroy(),this.inputState.draggedContent=null,this.mountStyles(),this.updateAttrs(),this.bidiCache=[]}finally{this.updateState=0}n&&this.focus(),this.requestMeasure()}updatePlugins(e){let t=e.startState.facet(as),n=e.state.facet(as);if(t!=n){let r=[];for(let i of n){let n=t.indexOf(i);if(n<0)r.push(new ss(i));else{let t=this.plugins[n];t.mustUpdate=e,r.push(t)}}for(let t of this.plugins)t.mustUpdate!=e&&t.destroy(this);this.plugins=r,this.pluginMap.clear()}else for(let t of this.plugins)t.mustUpdate=e;for(let e=0;e<this.plugins.length;e++)this.plugins[e].update(this);t!=n&&this.inputState.ensureHandlers(this.plugins)}docViewUpdate(){for(let e of this.plugins){let t=e.value;if(t&&t.docViewUpdate)try{t.docViewUpdate(this)}catch(e){ns(this.state,e,`doc view update listener`)}}}measure(e=!0){if(this.destroyed)return;if(this.measureScheduled>-1&&this.win.cancelAnimationFrame(this.measureScheduled),this.observer.delayedAndroidKey){this.measureScheduled=-1,this.requestMeasure();return}this.measureScheduled=0,e&&this.observer.forceFlush();let t=null,n=this.viewState.scrollParent,r=this.viewState.getScrollOffset(),{scrollAnchorPos:i,scrollAnchorHeight:a,scaleY:o}=this.viewState;Math.abs(r-this.viewState.scrollOffset)>1&&(a=-1),this.viewState.scrollAnchorHeight=-1;try{for(let e=0;;e++){if(a<0){if(ha(n||this.win))i=-1,a=this.viewState.heightMap.height;else{let e=this.viewState.scrollAnchorAt(r);i=e.from,a=e.top}o=this.viewState.scaleY}this.updateState=1;let s=this.viewState.measure();if(!s&&!this.measureRequests.length&&this.viewState.scrollTarget==null)break;if(e>5){console.warn(this.measureRequests.length?`Measure loop restarted more than 5 times`:`Viewport failed to stabilize`);break}let c=[];s&4||([this.measureRequests,c]=[c,this.measureRequests]);let l=c.map(e=>{try{return e.read(this)}catch(e){return ns(this.state,e),gp}}),u=Ss.create(this,this.state,[]),d=!1;u.flags|=s,t?t.flags|=s:t=u,this.updateState=2,u.empty||(this.updatePlugins(u),this.inputState.update(u),this.updateAttrs(),(d=this.docView.update(u))&&this.docViewUpdate());for(let e=0;e<c.length;e++)if(l[e]!=gp)try{let t=c[e];t.write&&t.write(l[e],this)}catch(e){ns(this.state,e)}if(d&&this.docView.updateSelection(!0),!u.viewportChanged&&this.measureRequests.length==0){if(this.viewState.editorHeight){if(this.viewState.scrollTarget){this.docView.scrollIntoView(this.viewState.scrollTarget),this.viewState.scrollTarget=null,a=-1;continue}{let e=(i<0?this.viewState.heightMap.height:this.viewState.lineBlockAt(i).top)/this.viewState.scaleY-a/o;if((e>1||e<-1)&&(n==this.scrollDOM||this.hasFocus||Math.max(this.inputState.lastWheelEvent,this.inputState.lastTouchTime)>Date.now()-100)){r+=e,I.ios&&this.inputState.lastIOSMomentumScroll>Date.now()-100?this.inputState.offsetContentBy(e,n):i<0?n?n.scrollTop=n.scrollHeight:this.win.scrollTo(0,1e9):n?n.scrollTop+=e:this.win.scrollBy(0,e),a=-1;continue}}}break}}}finally{this.updateState=0,this.measureScheduled=-1}if(t&&!t.empty)for(let e of this.state.facet(vo))e(t)}get themeClasses(){return np+` `+(this.state.facet(tp)?ip:rp)+` `+this.state.facet(ep)}updateAttrs(){let e=vp(this,cs,{class:`cm-editor`+(this.hasFocus?` cm-focused `:` `)+this.themeClasses}),t={spellcheck:`false`,autocorrect:`off`,autocapitalize:`off`,writingsuggestions:`false`,translate:`no`,contenteditable:this.state.facet(rs)?`true`:`false`,class:`cm-content`,style:`${I.tabSize}: ${this.state.tabSize}`,role:`textbox`,"aria-multiline":`true`};this.state.readOnly&&(t[`aria-readonly`]=`true`),vp(this,ls,t);let n=this.observer.ignore(()=>{let n=oi(this.contentDOM,this.contentAttrs,t),r=oi(this.dom,this.editorAttrs,e);return n||r});return this.editorAttrs=e,this.contentAttrs=t,n}showAnnouncements(t){let n=!0;for(let r of t)for(let t of r.effects)if(t.is(e.announce)){n&&=(this.announceDOM.textContent=``,this.win.clearTimeout(this.clearAnnouncement),this.clearAnnouncement=this.win.setTimeout(()=>{this.announceDOM.textContent=`\xA0`},200),!1);let e=this.announceDOM.appendChild(document.createElement(`div`));e.textContent=t.value}}mountStyles(){this.styleModules=this.state.facet(bs);let t=this.state.facet(e.cspNonce);lr.mount(this.root,this.styleModules.concat(sp).reverse(),t?{nonce:t}:void 0)}readMeasured(){if(this.updateState==2)throw Error(`Reading the editor layout isn't allowed during an update`);this.updateState==0&&this.measureScheduled>-1&&this.measure(!1)}requestMeasure(e){if(this.measureScheduled<0&&(this.measureScheduled=this.win.requestAnimationFrame(()=>this.measure())),e){if(this.measureRequests.indexOf(e)>-1)return;if(e.key!=null){for(let t=0;t<this.measureRequests.length;t++)if(this.measureRequests[t].key===e.key){this.measureRequests[t]=e;return}}this.measureRequests.push(e)}}plugin(e){let t=this.pluginMap.get(e);return(t===void 0||t&&t.plugin!=e)&&this.pluginMap.set(e,t=this.plugins.find(t=>t.plugin==e)||null),t&&t.update(this).value}get documentTop(){return this.contentDOM.getBoundingClientRect().top+this.viewState.paddingTop}get documentPadding(){return{top:this.viewState.paddingTop,bottom:this.viewState.paddingBottom}}get scaleX(){return this.viewState.scaleX}get scaleY(){return this.viewState.scaleY}elementAtHeight(e){return this.readMeasured(),this.viewState.elementAtHeight(e)}lineBlockAtHeight(e){return this.readMeasured(),this.viewState.lineBlockAtHeight(e)}get viewportLineBlocks(){return this.viewState.viewportLines}lineBlockAt(e){return this.viewState.lineBlockAt(e)}get contentHeight(){return this.viewState.contentHeight}moveByChar(e,t,n){return yl(this,e,ml(this,e,t,n))}moveByGroup(e,t){return yl(this,e,ml(this,e,t,t=>hl(this,e.head,t)))}visualLineSide(e,t){return t?O.cursor(e.to,1):O.cursor(e.from,-1)}moveToLineBoundary(e,t,n=!0){return pl(this,e,t,n)}moveVertically(e,t,n){return yl(this,e,gl(this,e,t,n))}domAtPos(e,t=1){return this.docView.domAtPos(e,t)}posAtDOM(e,t=0){return this.docView.posFromDOM(e,t)}posAtCoords(e,t=!0){this.readMeasured();let n=xl(this,e,t);return n&&n.pos}posAndSideAtCoords(e,t=!0){return this.readMeasured(),xl(this,e,t)}coordsAtPos(e,t=1){this.readMeasured();let n=this.state.doc.lineAt(e),r=this.bidiSpans(n),i=r[to.find(r,e-n.from,-1,t)];return n.length&&(e==n.from&&t<0||e==n.to&&t>0)&&i.dir!=this.textDirectionAt(n.from)&&(e==n.to?(e=n.from+i.from,t=1):(e=n.from+i.to,t=-1)),this.docView.coordsAt(e,t,i.dir==B.RTL)}coordsForChar(e){return this.readMeasured(),this.docView.coordsForChar(e)}get defaultCharacterWidth(){return this.viewState.heightOracle.charWidth}get defaultLineHeight(){return this.viewState.heightOracle.lineHeight}get textDirection(){return this.viewState.defaultTextDirection}textDirectionAt(e){return!this.state.facet(Co)||e<this.viewport.from||e>this.viewport.to?this.textDirection:(this.readMeasured(),this.docView.textDirectionAt(e))}get lineWrapping(){return this.viewState.heightOracle.lineWrapping}bidiSpans(e){if(e.length>hp)return lo(e.length);let t=this.textDirectionAt(e.from),n;for(let r of this.bidiCache)if(r.from==e.from&&r.dir==t&&(r.fresh||no(r.isolates,n=hs(this,e))))return r.order;n||=hs(this,e);let r=co(e.text,t,n);return this.bidiCache.push(new _p(e.from,e.to,t,n,!0,r)),r}get hasFocus(){return(this.dom.ownerDocument.hasFocus()||I.safari&&this.inputState?.lastContextMenu>Date.now()-3e4)&&this.root.activeElement==this.contentDOM}focus(){this.observer.ignore(()=>{la(this.contentDOM),this.docView.updateSelection()})}setRoot(e){this._root!=e&&(this._root=e,this.observer.setWindow((e.nodeType==9?e:e.ownerDocument).defaultView||window),this.mountStyles())}destroy(){this.root.activeElement==this.contentDOM&&this.contentDOM.blur();for(let e of this.plugins)e.destroy(this);this.plugins=[],this.inputState.destroy(),this.docView.destroy(),this.dom.remove(),this.observer.destroy(),this.win.clearTimeout(this.clearAnnouncement),this.measureScheduled>-1&&this.win.cancelAnimationFrame(this.measureScheduled),this.destroyed=!0}static scrollIntoView(e,t={}){return es.of(new Eo(typeof e==`number`?O.cursor(e):e,t.y??`nearest`,t.x??`nearest`,t.yMargin??5,t.xMargin??5))}scrollSnapshot(){let{scrollTop:e,scrollLeft:t}=this.scrollDOM,n=this.viewState.scrollAnchorAt(e);return es.of(new Eo(O.cursor(n.from),`start`,`start`,n.top-e,t,!0))}setTabFocusMode(e){e==null?this.inputState.tabFocusMode=this.inputState.tabFocusMode<0?0:-1:typeof e==`boolean`?this.inputState.tabFocusMode=e?0:-1:this.inputState.tabFocusMode!=0&&(this.inputState.tabFocusMode=Date.now()+e)}static domEventHandlers(e){return os.define(()=>({}),{eventHandlers:e})}static domEventObservers(e){return os.define(()=>({}),{eventObservers:e})}static theme(e,t){let n=lr.newName(),r=[ep.of(n),bs.of(op(`.${n}`,e))];return t&&t.dark&&r.push(tp.of(!0)),r}static baseTheme(e){return ot.lowest(bs.of(op(`.`+np,e,ap)))}static findFromDOM(e){let t=e.querySelector(`.cm-content`);return(t&&H.get(t)||H.get(e))?.root?.view||null}};G.styleModule=bs,G.inputHandler=yo,G.clipboardInputFilter=xo,G.clipboardOutputFilter=So,G.scrollHandler=To,G.focusChangeEffect=bo,G.perLineTextDirection=Co,G.exceptionSink=_o,G.updateListener=vo,G.editable=rs,G.mouseSelectionStyle=go,G.dragMovesSelection=ho,G.clickAddsSelectionRange=mo,G.decorations=us,G.blockWrappers=ds,G.outerDecorations=fs,G.atomicRanges=ps,G.bidiIsolatedRanges=ms,G.cursorScrollMargin=k.define({combine:e=>{let t=5,n=5;for(let r of e)typeof r==`number`?t=n=r:{x:t,y:n}=r;return{x:t,y:n}}}),G.coveredMargins=vs,G.scrollMargins=_s,G.darkTheme=tp,G.cspNonce=k.define({combine:e=>e.length?e[0]:``}),G.contentAttributes=ls,G.editorAttributes=cs,G.lineWrapping=G.contentAttributes.of({class:`cm-lineWrapping`}),G.announce=A.define();var hp=4096,gp={},_p=class e{constructor(e,t,n,r,i,a){this.from=e,this.to=t,this.dir=n,this.isolates=r,this.fresh=i,this.order=a}static update(t,n){if(n.empty&&!t.some(e=>e.fresh))return t;let r=[],i=t.length?t[t.length-1].dir:B.LTR;for(let a=Math.max(0,t.length-10);a<t.length;a++){let o=t[a];o.dir==i&&!n.touchesRange(o.from,o.to)&&r.push(new e(n.mapPos(o.from,1),n.mapPos(o.to,-1),o.dir,o.isolates,!1,o.order))}return r}};function vp(e,t,n){for(let r=e.state.facet(t),i=r.length-1;i>=0;i--){let t=r[i],a=typeof t==`function`?t(e):t;a&&ni(a,n)}return n}var yp=I.mac?`mac`:I.windows?`win`:I.linux?`linux`:`key`;function bp(e,t){let n=e.split(/-(?!$)/),r=n[n.length-1],i,a,o,s;r==`Space`&&(r=` `);for(let e=0;e<n.length-1;++e){let r=n[e];if(/^(cmd|meta|m)$/i.test(r))s=!0;else if(/^a(lt)?$/i.test(r))i=!0;else if(/^(c|ctrl|control)$/i.test(r))a=!0;else if(/^s(hift)?$/i.test(r))o=!0;else if(/^mod$/i.test(r))t==`mac`?s=!0:a=!0;else throw Error(`Unrecognized modifier name: `+r)}return i&&(r=`Alt-`+r),a&&(r=`Ctrl-`+r),s&&(r=`Meta-`+r),o&&(r=`Shift-`+r),r}function xp(e,t,n){return t.altKey&&(e=`Alt-`+e),t.ctrlKey&&(e=`Ctrl-`+e),t.metaKey&&(e=`Meta-`+e),n!==!1&&t.shiftKey&&(e=`Shift-`+e),e}var Sp=ot.default(G.domEventHandlers({keydown(e,t){return nm(function(e){let t=e.facet(Cp),n=wp.get(t);return n||wp.set(t,n=em(t.reduce((e,t)=>e.concat(t),[]))),n}(t.state),e,t,`editor`)}})),Cp=k.define({enables:Sp}),wp=new WeakMap,Tp=null,Ep=4e3;function em(e,t=yp){let n=Object.create(null),r=Object.create(null),i=(e,t)=>{let n=r[e];if(n==null)r[e]=t;else if(n!=t)throw Error(`Key binding `+e+` is used both as a regular binding and as a multi-stroke prefix`)},a=(e,r,a,o,s)=>{let c=n[e]||(n[e]=Object.create(null)),l=r.split(/ (?!$)/).map(e=>bp(e,t));for(let t=1;t<l.length;t++){let n=l.slice(0,t).join(` `);i(n,!0),c[n]||(c[n]={preventDefault:!0,stopPropagation:!1,run:[t=>{let r=Tp={view:t,prefix:n,scope:e};return setTimeout(()=>{Tp==r&&(Tp=null)},Ep),!0}]})}let u=l.join(` `);i(u,!1);let d=c[u]||(c[u]={preventDefault:!1,stopPropagation:!1,run:(c._any?.run)?.slice()||[]});a&&d.run.push(a),o&&(d.preventDefault=!0),s&&(d.stopPropagation=!0)};for(let r of e){let e=r.scope?r.scope.split(` `):[`editor`];if(r.any)for(let t of e){let e=n[t]||(n[t]=Object.create(null));e._any||={preventDefault:!1,stopPropagation:!1,run:[]};let{any:i}=r;for(let t in e)e[t].run.push(e=>i(e,tm))}let i=r[t]||r.key;if(i)for(let t of e)a(t,i,r.run,r.preventDefault,r.stopPropagation),r.shift&&a(t,`Shift-`+i,r.shift,r.preventDefault,r.stopPropagation)}return n}var tm=null;function nm(e,t,n,r){tm=t;let i=vr(t),a=(de(i,0)<65536?1:2)==i.length&&i!=` `,o=``,s=!1,c=!1,l=!1;Tp&&Tp.view==n&&Tp.scope==r&&(o=Tp.prefix+` `,hu.indexOf(t.keyCode)<0&&(c=!0,Tp=null));let u=new Set,d=e=>{if(e){for(let t of e.run)if(!u.has(t)&&(u.add(t),t(n)))return e.stopPropagation&&(l=!0),!0;e.preventDefault&&(e.stopPropagation&&(l=!0),c=!0)}return!1},f=e[r],p,m;return f&&(d(f[o+xp(i,t,!a)])?s=!0:a&&(t.altKey||t.metaKey||t.ctrlKey)&&!(I.windows&&t.ctrlKey&&t.altKey)&&!(I.mac&&t.altKey&&!(t.ctrlKey||t.metaKey))&&(p=pr[t.keyCode])&&p!=i?(d(f[o+xp(p,t,!0)])||t.shiftKey&&(m=mr[t.keyCode])!=i&&m!=p&&d(f[o+xp(m,t,!1)]))&&(s=!0):a&&t.shiftKey&&d(f[o+xp(i,t,!0)])&&(s=!0),!s&&d(f._any)&&(s=!0)),c&&(s=!0),s&&l&&t.stopPropagation(),tm=null,s}var rm=class e{constructor(e,t,n,r,i){this.className=e,this.left=t,this.top=n,this.width=r,this.height=i}draw(){let e=document.createElement(`div`);return e.className=this.className,this.adjust(e),e}update(e,t){return t.className==this.className&&(this.adjust(e),!0)}adjust(e){e.style.left=this.left+`px`,e.style.top=this.top+`px`,this.width!=null&&(e.style.width=this.width+`px`),e.style.height=this.height+`px`}eq(e){return this.left==e.left&&this.top==e.top&&this.width==e.width&&this.height==e.height&&this.className==e.className}static forRange(t,n,r){if(r.empty){let i=t.coordsAtPos(r.head,r.assoc||1);if(!i)return[];let a=im(t);return[new e(n,i.left-a.left,i.top-a.top,null,i.bottom-i.top)]}return om(t,n,r)}};function im(e){let t=e.scrollDOM.getBoundingClientRect();return{left:(e.textDirection==B.LTR?t.left:t.right-e.scrollDOM.clientWidth*e.scaleX)-e.scrollDOM.scrollLeft*e.scaleX,top:t.top-e.scrollDOM.scrollTop*e.scaleY}}function am(e,t,n,r){let i=e.coordsAtPos(t,n*2);if(!i)return r;let a=e.dom.getBoundingClientRect(),o=(i.top+i.bottom)/2,s=e.posAtCoords({x:a.left+1,y:o}),c=e.posAtCoords({x:a.right-1,y:o});return s==null||c==null?r:{from:Math.max(r.from,Math.min(s,c)),to:Math.min(r.to,Math.max(s,c))}}function om(e,t,n){if(n.to<=e.viewport.from||n.from>=e.viewport.to)return[];let r=Math.max(n.from,e.viewport.from),i=Math.min(n.to,e.viewport.to),a=e.textDirection==B.LTR,o=e.contentDOM,s=o.getBoundingClientRect(),c=im(e),l=o.querySelector(`.cm-line`),u=l&&window.getComputedStyle(l),d=s.left+(u?parseInt(u.paddingLeft)+Math.min(0,parseInt(u.textIndent)):0),f=s.right-(u?parseInt(u.paddingRight):0),p=fl(e,r,1),m=fl(e,i,-1),h=p.type==L.Text?p:null,g=m.type==L.Text?m:null;if(h&&(e.lineWrapping||p.widgetLineBreaks)&&(h=am(e,r,1,h)),g&&(e.lineWrapping||m.widgetLineBreaks)&&(g=am(e,i,-1,g)),h&&g&&h.from==g.from&&h.to==g.to)return v(y(n.from,n.to,h));{let t=h?y(n.from,null,h):b(p,!1),r=g?y(null,n.to,g):b(m,!0),i=[];return(h||p).to<(g||m).from-(h&&g?1:0)||p.widgetLineBreaks>1&&t.bottom+e.defaultLineHeight/2<r.top?i.push(_(d,t.bottom,f,r.top)):t.bottom<r.top&&e.elementAtHeight((t.bottom+r.top)/2).type==L.Text&&(t.bottom=r.top=(t.bottom+r.top)/2),v(t).concat(i).concat(v(r))}function _(e,n,r,i){return new rm(t,e-c.left,n-c.top,Math.max(0,r-e),i-n)}function v({top:e,bottom:t,horizontal:n}){let r=[];for(let i=0;i<n.length;i+=2)r.push(_(n[i],e,n[i+1],t));return r}function y(t,n,r){let i=1e9,o=-1e9,s=[];function c(t,n,c,l,u){let p=e.coordsAtPos(t,t==r.to?-2:2),m=e.coordsAtPos(c,c==r.from?2:-2);p&&m&&(i=Math.min(p.top,m.top,i),o=Math.max(p.bottom,m.bottom,o),u==B.LTR?s.push(a&&n?d:p.left,a&&l?f:m.right):s.push(!a&&l?d:m.left,!a&&n?f:p.right))}let l=t??r.from,u=n??r.to;for(let r of e.visibleRanges)if(r.to>l&&r.from<u)for(let i=Math.max(r.from,l),a=Math.min(r.to,u);;){let r=e.state.doc.lineAt(i);for(let o of e.bidiSpans(r)){let e=o.from+r.from,s=o.to+r.from;if(e>=a)break;s>i&&c(Math.max(e,i),t==null&&e<=l,Math.min(s,a),n==null&&s>=u,o.dir)}if((i=r.to+1)>=a)break}return s.length==0&&c(l,t==null,u,n==null,e.textDirection),{top:i,bottom:o,horizontal:s}}function b(e,t){let n=s.top+(t?e.top:e.bottom);return{top:n,bottom:n,horizontal:[]}}}function sm(e,t){return e.constructor==t.constructor&&e.eq(t)}var cm=class{constructor(e,t){this.view=e,this.layer=t,this.drawn=[],this.scaleX=1,this.scaleY=1,this.measureReq={read:this.measure.bind(this),write:this.draw.bind(this)},this.dom=e.scrollDOM.appendChild(document.createElement(`div`)),this.dom.classList.add(`cm-layer`),t.above&&this.dom.classList.add(`cm-layer-above`),t.class&&this.dom.classList.add(t.class),this.scale(),this.dom.setAttribute(`aria-hidden`,`true`),this.setOrder(e.state),e.requestMeasure(this.measureReq),t.mount&&t.mount(this.dom,e)}update(e){e.startState.facet(lm)!=e.state.facet(lm)&&this.setOrder(e.state),(this.layer.update(e,this.dom)||e.geometryChanged)&&(this.scale(),e.view.requestMeasure(this.measureReq))}docViewUpdate(e){this.layer.updateOnDocViewUpdate!==!1&&e.requestMeasure(this.measureReq)}setOrder(e){let t=0,n=e.facet(lm);for(;t<n.length&&n[t]!=this.layer;)t++;this.dom.style.zIndex=String((this.layer.above?150:-1)-t)}measure(){return this.layer.markers(this.view)}scale(){let{scaleX:e,scaleY:t}=this.view;(e!=this.scaleX||t!=this.scaleY)&&(this.scaleX=e,this.scaleY=t,this.dom.style.transform=`scale(${1/e}, ${1/t})`)}draw(e){if(e.length!=this.drawn.length||e.some((e,t)=>!sm(e,this.drawn[t]))){let t=this.dom.firstChild,n=0;for(let r of e)r.update&&t&&r.constructor&&this.drawn[n].constructor&&r.update(t,this.drawn[n])?(t=t.nextSibling,n++):this.dom.insertBefore(r.draw(),t);for(;t;){let e=t.nextSibling;t.remove(),t=e}this.drawn=e,I.webkit&&(this.dom.style.display=this.dom.firstChild?``:`none`)}}destroy(){this.layer.destroy&&this.layer.destroy(this.dom,this.view),this.dom.remove()}},lm=k.define();function um(e){return[os.define(t=>new cm(t,e)),lm.of(e)]}var dm=!I.ios,fm=k.define({combine(e){return dn(e,{cursorBlinkRate:1200,drawRangeCursor:!0,iosSelectionHandles:!0},{cursorBlinkRate:(e,t)=>Math.min(e,t),drawRangeCursor:(e,t)=>e||t})}});function pm(e={}){return[fm.of(e),hm,_m,ym,wo.of(!0)]}function mm(e){return e.startState.facet(fm)!=e.state.facet(fm)}var hm=um({above:!0,markers(e){let{state:t}=e,n=t.facet(fm),r=[];for(let i of t.selection.ranges){let a=i==t.selection.main;if(i.empty||n.drawRangeCursor&&!(a&&I.ios&&n.iosSelectionHandles)){let t=a?`cm-cursor cm-cursor-primary`:`cm-cursor cm-cursor-secondary`,n=i.empty?i:O.cursor(i.head,i.assoc);for(let i of rm.forRange(e,t,n))r.push(i)}}return r},update(e,t){e.transactions.some(e=>e.selection)&&(t.style.animationName=t.style.animationName==`cm-blink`?`cm-blink2`:`cm-blink`);let n=mm(e);return n&&gm(e.state,t),e.docChanged||e.selectionSet||n},mount(e,t){gm(t.state,e)},class:`cm-cursorLayer`});function gm(e,t){t.style.animationDuration=e.facet(fm).cursorBlinkRate+`ms`}var _m=um({above:!1,markers(e){let t=[],{main:n,ranges:r}=e.state.selection;for(let i of r)if(!i.empty&&(dm||i!=n))for(let n of rm.forRange(e,`cm-selectionBackground`,i))t.push(n);if(I.ios&&!n.empty&&e.state.facet(fm).iosSelectionHandles){for(let r of rm.forRange(e,`cm-selectionHandle cm-selectionHandle-start`,O.cursor(n.from,1)))t.push(r);for(let r of rm.forRange(e,`cm-selectionHandle cm-selectionHandle-end`,O.cursor(n.to,1)))t.push(r)}return t},update(e,t){return e.docChanged||e.selectionSet||e.viewportChanged||mm(e)},class:`cm-selectionLayer`}),vm=I.gecko&&I.gecko_version==153?`#ffffff01`:`transparent`,ym=ot.highest(G.theme({".cm-line":{...dm?{"& ::selection, &::selection":{backgroundColor:`${vm} !important`}}:{},caretColor:`transparent !important`},".cm-content":{caretColor:`transparent !important`,"& :focus":{caretColor:`initial !important`,...dm?{"&::selection, & ::selection":{backgroundColor:`Highlight !important`}}:{}}}}));/x/.unicode;var bm=class extends fn{compare(e){return this==e||this.constructor==e.constructor&&this.eq(e)}eq(e){return!1}destroy(e){}};bm.prototype.elementClass=``,bm.prototype.toDOM=void 0,bm.prototype.mapMode=pe.TrackBefore,bm.prototype.startSide=bm.prototype.endSide=-1,bm.prototype.point=!0;var xm=k.define(),Sm=k.define(),Cm=k.define(),wm=k.define({combine:e=>e.some(e=>e)}),Tm=os.fromClass(class{constructor(e){this.view=e,this.domAfter=null,this.prevViewport=e.viewport,this.dom=document.createElement(`div`),this.dom.className=`cm-gutters cm-gutters-before`,this.dom.setAttribute(`aria-hidden`,`true`),this.dom.style.minHeight=this.view.contentHeight/this.view.scaleY+`px`,this.gutters=e.state.facet(Cm).map(t=>new nh(e,t)),this.fixed=!e.state.facet(wm);for(let e of this.gutters)e.config.side==`after`?this.getDOMAfter().appendChild(e.dom):this.dom.appendChild(e.dom);this.fixed&&(this.dom.style.position=`sticky`),this.syncGutters(!1),e.scrollDOM.insertBefore(this.dom,e.contentDOM)}getDOMAfter(){return this.domAfter||(this.domAfter=document.createElement(`div`),this.domAfter.className=`cm-gutters cm-gutters-after`,this.domAfter.setAttribute(`aria-hidden`,`true`),this.domAfter.style.minHeight=this.view.contentHeight/this.view.scaleY+`px`,this.domAfter.style.position=this.fixed?`sticky`:``,this.view.scrollDOM.appendChild(this.domAfter)),this.domAfter}update(e){if(this.updateGutters(e)){let t=this.prevViewport,n=e.view.viewport,r=Math.min(t.to,n.to)-Math.max(t.from,n.from);this.syncGutters(r<(n.to-n.from)*.8)}if(e.geometryChanged){let e=this.view.contentHeight/this.view.scaleY+`px`;this.dom.style.minHeight=e,this.domAfter&&(this.domAfter.style.minHeight=e)}this.view.state.facet(wm)!=!this.fixed&&(this.fixed=!this.fixed,this.dom.style.position=this.fixed?`sticky`:``,this.domAfter&&(this.domAfter.style.position=this.fixed?`sticky`:``)),this.prevViewport=e.view.viewport}syncGutters(e){let t=this.dom.nextSibling;e&&(this.dom.remove(),this.domAfter&&this.domAfter.remove());let n=N.iter(this.view.state.facet(xm),this.view.viewport.from),r=[],i=this.gutters.map(e=>new th(e,this.view.viewport,-this.view.documentPadding.top));for(let e of this.view.viewportLineBlocks)if(r.length&&(r=[]),Array.isArray(e.type)){let t=!0;for(let a of e.type)if(a.type==L.Text&&t){eh(n,r,a.from);for(let e of i)e.line(this.view,a,r);t=!1}else if(a.widget)for(let e of i)e.widget(this.view,a)}else if(e.type==L.Text){eh(n,r,e.from);for(let t of i)t.line(this.view,e,r)}else if(e.widget)for(let t of i)t.widget(this.view,e);for(let e of i)e.finish();e&&(this.view.scrollDOM.insertBefore(this.dom,t),this.domAfter&&this.view.scrollDOM.appendChild(this.domAfter))}updateGutters(e){let t=e.startState.facet(Cm),n=e.state.facet(Cm),r=e.docChanged||e.heightChanged||e.viewportChanged||!N.eq(e.startState.facet(xm),e.state.facet(xm),e.view.viewport.from,e.view.viewport.to);if(t==n)for(let t of this.gutters)t.update(e)&&(r=!0);else{r=!0;let i=[];for(let r of n){let n=t.indexOf(r);n<0?i.push(new nh(this.view,r)):(this.gutters[n].update(e),i.push(this.gutters[n]))}for(let e of this.gutters)e.dom.remove(),i.indexOf(e)<0&&e.destroy();for(let e of i)e.config.side==`after`?this.getDOMAfter().appendChild(e.dom):this.dom.appendChild(e.dom);this.gutters=i}return r}destroy(){for(let e of this.gutters)e.destroy();this.dom.remove(),this.domAfter&&this.domAfter.remove()}},{provide:e=>G.coveredMargins.of(t=>{let n=t.plugin(e);if(!n||n.gutters.length==0||!n.fixed)return null;let r=n.dom.getBoundingClientRect(),i=n.domAfter?.getBoundingClientRect();return t.textDirection==B.LTR?{left:r.right,right:i?.left,elt:n.dom}:{right:r.left,left:i?.right,elt:n.dom}})});function Em(e){return Array.isArray(e)?e:[e]}function eh(e,t,n){for(;e.value&&e.from<=n;)e.from==n&&t.push(e.value),e.next()}var th=class{constructor(e,t,n){this.gutter=e,this.height=n,this.i=0,this.cursor=N.iter(e.markers,t.from)}addElement(e,t,n){let{gutter:r}=this,i=(t.top-this.height)/e.scaleY,a=t.height/e.scaleY;if(this.i==r.elements.length){let t=new rh(e,a,i,n);r.elements.push(t),r.dom.appendChild(t.dom)}else r.elements[this.i].update(e,a,i,n);this.height=t.bottom,this.i++}line(e,t,n){let r=[];eh(this.cursor,r,t.from),n.length&&(r=r.concat(n));let i=this.gutter.config.lineMarker(e,t,r);i&&r.unshift(i);let a=this.gutter;(r.length!=0||a.config.renderEmptyElements)&&this.addElement(e,t,r)}widget(e,t){let n=this.gutter.config.widgetMarker(e,t.widget,t),r=n?[n]:null;for(let n of e.state.facet(Sm)){let i=n(e,t.widget,t);i&&(r||=[]).push(i)}r&&this.addElement(e,t,r)}finish(){let e=this.gutter;for(;e.elements.length>this.i;){let t=e.elements.pop();e.dom.removeChild(t.dom),t.destroy()}}},nh=class{constructor(e,t){this.view=e,this.config=t,this.elements=[],this.spacer=null,this.dom=document.createElement(`div`),this.dom.className=`cm-gutter`+(this.config.class?` `+this.config.class:``);for(let n in t.domEventHandlers)this.dom.addEventListener(n,r=>{let i=r.target,a;if(i!=this.dom&&this.dom.contains(i)){for(;i.parentNode!=this.dom;)i=i.parentNode;let e=i.getBoundingClientRect();a=(e.top+e.bottom)/2}else a=r.clientY;let o=e.lineBlockAtHeight(a-e.documentTop);t.domEventHandlers[n](e,o,r)&&r.preventDefault()});this.markers=Em(t.markers(e)),t.initialSpacer&&(this.spacer=new rh(e,0,0,[t.initialSpacer(e)]),this.dom.appendChild(this.spacer.dom),this.spacer.dom.style.cssText+=`visibility: hidden; pointer-events: none`)}update(e){let t=this.markers;if(this.markers=Em(this.config.markers(e.view)),this.spacer&&this.config.updateSpacer){let t=this.config.updateSpacer(this.spacer.markers[0],e);t!=this.spacer.markers[0]&&this.spacer.update(e.view,0,0,[t])}let n=e.view.viewport;return!N.eq(this.markers,t,n.from,n.to)||(this.config.lineMarkerChange?this.config.lineMarkerChange(e):!1)}destroy(){for(let e of this.elements)e.destroy()}},rh=class{constructor(e,t,n,r){this.height=-1,this.above=0,this.markers=[],this.dom=document.createElement(`div`),this.dom.className=`cm-gutterElement`,this.update(e,t,n,r)}update(e,t,n,r){this.height!=t&&(this.height=t,this.dom.style.height=t+`px`),this.above!=n&&(this.dom.style.marginTop=(this.above=n)?n+`px`:``),ih(this.markers,r)||this.setMarkers(e,r)}setMarkers(e,t){let n=`cm-gutterElement`,r=this.dom.firstChild;for(let i=0,a=0;;){let o=a,s=i<t.length?t[i++]:null,c=!1;if(s){let e=s.elementClass;e&&(n+=` `+e);for(let e=a;e<this.markers.length;e++)if(this.markers[e].compare(s)){o=e,c=!0;break}}else o=this.markers.length;for(;a<o;){let e=this.markers[a++];if(e.toDOM){e.destroy(r);let t=r.nextSibling;r.remove(),r=t}}if(!s)break;s.toDOM&&(c?r=r.nextSibling:this.dom.insertBefore(s.toDOM(e),r)),c&&a++}this.dom.className=n,this.markers=t}destroy(){this.setMarkers(null,[])}};function ih(e,t){if(e.length!=t.length)return!1;for(let n=0;n<e.length;n++)if(!e[n].compare(t[n]))return!1;return!0}var ah=k.define(),oh=k.define(),sh=k.define({combine(e){return dn(e,{formatNumber:String,domEventHandlers:{}},{domEventHandlers(e,t){let n=Object.assign({},e);for(let e in t){let r=n[e],i=t[e];n[e]=r?(e,t,n)=>r(e,t,n)||i(e,t,n):i}return n}})}}),ch=class extends bm{constructor(e){super(),this.number=e}eq(e){return this.number==e.number}toDOM(){return document.createTextNode(this.number)}};function lh(e,t){return e.state.facet(sh).formatNumber(t,e.state)}var uh=Cm.compute([sh],e=>({class:`cm-lineNumbers`,renderEmptyElements:!1,markers(e){return e.state.facet(ah)},lineMarker(e,t,n){return n.some(e=>e.toDOM)?null:new ch(lh(e,e.state.doc.lineAt(t.from).number))},widgetMarker:(e,t,n)=>{for(let r of e.state.facet(oh)){let i=r(e,t,n);if(i)return i}return null},lineMarkerChange:e=>e.startState.facet(sh)!=e.state.facet(sh),initialSpacer(e){return new ch(lh(e,fh(e.state.doc.lines)))},updateSpacer(e,t){let n=lh(t.view,fh(t.view.state.doc.lines));return n==e.number?e:new ch(n)},domEventHandlers:e.facet(sh).domEventHandlers,side:`before`}));function dh(e={}){return[sh.of(e),[Tm],uh]}function fh(e){let t=9;for(;t<e;)t=t*10+9;return t}var ph=1024,mh=0,hh=class{constructor(e,t){this.from=e,this.to=t}},K=class{constructor(e={}){this.id=mh++,this.perNode=!!e.perNode,this.deserialize=e.deserialize||(()=>{throw Error(`This node type doesn't define a deserialize function`)}),this.combine=e.combine||null}add(e){if(this.perNode)throw RangeError(`Can't add per-node props to node types`);return typeof e!=`function`&&(e=vh.match(e)),t=>{let n=e(t);return n===void 0?null:[this,n]}}};K.closedBy=new K({deserialize:e=>e.split(` `)}),K.openedBy=new K({deserialize:e=>e.split(` `)}),K.group=new K({deserialize:e=>e.split(` `)}),K.isolate=new K({deserialize:e=>{if(e&&e!=`rtl`&&e!=`ltr`&&e!=`auto`)throw RangeError(`Invalid value for isolate: `+e);return e||`auto`}}),K.contextHash=new K({perNode:!0}),K.lookAhead=new K({perNode:!0}),K.mounted=new K({perNode:!0});var gh=class{constructor(e,t,n,r=!1){this.tree=e,this.overlay=t,this.parser=n,this.bracketed=r}static get(e){return e&&e.props&&e.props[K.mounted.id]}},_h=Object.create(null),vh=class e{constructor(e,t,n,r=0){this.name=e,this.props=t,this.id=n,this.flags=r}static define(t){let n=t.props&&t.props.length?Object.create(null):_h,r=+!!t.top|(t.skipped?2:0)|(t.error?4:0)|(t.name==null?8:0),i=new e(t.name||``,n,t.id,r);if(t.props){for(let e of t.props)if(Array.isArray(e)||(e=e(i)),e){if(e[0].perNode)throw RangeError(`Can't store a per-node prop on a node type`);n[e[0].id]=e[1]}}return i}prop(e){return this.props[e.id]}get isTop(){return(this.flags&1)>0}get isSkipped(){return(this.flags&2)>0}get isError(){return(this.flags&4)>0}get isAnonymous(){return(this.flags&8)>0}is(e){if(typeof e==`string`){if(this.name==e)return!0;let t=this.prop(K.group);return t?t.indexOf(e)>-1:!1}return this.id==e}static match(e){let t=Object.create(null);for(let n in e)for(let r of n.split(` `))t[r]=e[n];return e=>{for(let n=e.prop(K.group),r=-1;r<(n?n.length:0);r++){let i=t[r<0?e.name:n[r]];if(i)return i}}}};vh.none=new vh(``,Object.create(null),0,8);var yh=class e{constructor(e){this.types=e;for(let t=0;t<e.length;t++)if(e[t].id!=t)throw RangeError(`Node type ids should correspond to array positions when creating a node set`)}extend(...t){let n=[];for(let e of this.types){let r=null;for(let n of t){let t=n(e);if(t){r||=Object.assign({},e.props);let n=t[1],i=t[0];i.combine&&i.id in r&&(n=i.combine(r[i.id],n)),r[i.id]=n}}n.push(r?new vh(e.name,r,e.id,e.flags):e)}return new e(n)}},bh=new WeakMap,xh=new WeakMap,q;{let e=q||={};e[e.ExcludeBuffers=1]=`ExcludeBuffers`,e[e.IncludeAnonymous=2]=`IncludeAnonymous`,e[e.IgnoreMounts=4]=`IgnoreMounts`,e[e.IgnoreOverlays=8]=`IgnoreOverlays`,e[e.EnterBracketed=16]=`EnterBracketed`}var J=class e{constructor(e,t,n,r,i){if(this.type=e,this.children=t,this.positions=n,this.length=r,this.props=null,i&&i.length){this.props=Object.create(null);for(let[e,t]of i)this.props[typeof e==`number`?e:e.id]=t}}toString(){let e=gh.get(this);if(e&&!e.overlay)return e.tree.toString();let t=``;for(let e of this.children){let n=e.toString();n&&(t&&(t+=`,`),t+=n)}return this.type.name?(/\W/.test(this.type.name)&&!this.type.isError?JSON.stringify(this.type.name):this.type.name)+(t.length?`(`+t+`)`:``):t}cursor(e=0){return new cg(this.topNode,e)}cursorAt(e,t=0,n=0){let r=new cg(bh.get(this)||this.topNode);return r.moveTo(e,t),bh.set(this,r._tree),r}get topNode(){return new eg(this,0,0,null)}resolve(e,t=0){let n=Th(bh.get(this)||this.topNode,e,t,!1);return bh.set(this,n),n}resolveInner(e,t=0){let n=Th(xh.get(this)||this.topNode,e,t,!0);return xh.set(this,n),n}resolveStack(e,t=0){return sg(this,e,t)}iterate(e){let{enter:t,leave:n,from:r=0,to:i=this.length}=e,a=e.mode||0,o=(a&q.IncludeAnonymous)>0;for(let e=this.cursor(a|q.IncludeAnonymous);;){let a=!1;if(e.from<=i&&e.to>=r&&(!o&&e.type.isAnonymous||t(e)!==!1)){if(e.firstChild())continue;a=!0}for(;a&&n&&(o||!e.type.isAnonymous)&&n(e),!e.nextSibling();){if(!e.parent())return;a=!0}}}prop(e){return e.perNode?this.props?this.props[e.id]:void 0:this.type.prop(e)}get propValues(){let e=[];if(this.props)for(let t in this.props)e.push([+t,this.props[t]]);return e}balance(t={}){return this.children.length<=8?this:pg(vh.none,this.children,this.positions,0,this.children.length,0,this.length,(t,n,r)=>new e(this.type,t,n,r,this.propValues),t.makeTree||((t,n,r)=>new e(vh.none,t,n,r)))}static build(e){return ug(e)}};J.empty=new J(vh.none,[],[],0);var Sh=class e{constructor(e,t){this.buffer=e,this.index=t}get id(){return this.buffer[this.index-4]}get start(){return this.buffer[this.index-3]}get end(){return this.buffer[this.index-2]}get size(){return this.buffer[this.index-1]}get pos(){return this.index}next(){this.index-=4}fork(){return new e(this.buffer,this.index)}},Ch=class e{constructor(e,t,n){this.buffer=e,this.length=t,this.set=n}get type(){return vh.none}toString(){let e=[];for(let t=0;t<this.buffer.length;)e.push(this.childString(t)),t=this.buffer[t+3];return e.join(`,`)}childString(e){let t=this.buffer[e],n=this.buffer[e+3],r=this.set.types[t],i=r.name;if(/\W/.test(i)&&!r.isError&&(i=JSON.stringify(i)),e+=4,n==e)return i;let a=[];for(;e<n;)a.push(this.childString(e)),e=this.buffer[e+3];return i+`(`+a.join(`,`)+`)`}findChild(e,t,n,r,i){let{buffer:a}=this,o=-1;for(let s=e;s!=t&&!(wh(i,r,a[s+1],a[s+2])&&(o=s,n>0));s=a[s+3]);return o}slice(t,n,r){let i=this.buffer,a=new Uint16Array(n-t),o=0;for(let e=t,s=0;e<n;){a[s++]=i[e++],a[s++]=i[e++]-r;let n=a[s++]=i[e++]-r;a[s++]=i[e++]-t,o=Math.max(o,n)}return new e(a,o,this.set)}};function wh(e,t,n,r){switch(e){case-2:return n<t;case-1:return r>=t&&n<t;case 0:return n<t&&r>t;case 1:return n<=t&&r>t;case 2:return r>t;case 4:return!0}}function Th(e,t,n,r){for(;e.from==e.to||(n<1?e.from>=t:e.from>t)||(n>-1?e.to<=t:e.to<t);){let t=!r&&e instanceof eg&&e.index<0?null:e.parent;if(!t)return e;e=t}let i=r?0:q.IgnoreOverlays;if(r)for(let r=e,a=r.parent;a;r=a,a=r.parent)r instanceof eg&&r.index<0&&a.enter(t,n,i)?.from!=r.from&&(e=a);for(;;){let r=e.enter(t,n,i);if(!r)return e;e=r}}var Eh=class{cursor(e=0){return new cg(this,e)}getChild(e,t=null,n=null){let r=tg(this,e,t,n);return r.length?r[0]:null}getChildren(e,t=null,n=null){return tg(this,e,t,n)}resolve(e,t=0){return Th(this,e,t,!1)}resolveInner(e,t=0){return Th(this,e,t,!0)}matchContext(e){return ng(this.parent,e)}enterUnfinishedNodesBefore(e){let t=this.childBefore(e),n=this;for(;t;){let e=t.lastChild;if(!e||e.to!=t.to)break;e.type.isError&&e.from==e.to?(n=t,t=e.prevSibling):t=e}return n}get node(){return this}get next(){return this.parent}},eg=class e extends Eh{constructor(e,t,n,r){super(),this._tree=e,this.from=t,this.index=n,this._parent=r}get type(){return this._tree.type}get name(){return this._tree.type.name}get to(){return this.from+this._tree.length}nextChild(t,n,r,i,a=0){for(let o=this;;){for(let{children:s,positions:c}=o._tree,l=n>0?s.length:-1;t!=l;t+=n){let l=s[t],u=c[t]+o.from,d;if(a&q.EnterBracketed&&l instanceof J&&(d=gh.get(l))&&!d.overlay&&d.bracketed&&r>=u&&r<=u+l.length||wh(i,r,u,u+l.length)){if(l instanceof Ch){if(a&q.ExcludeBuffers)continue;let e=l.findChild(0,l.buffer.length,n,r-u,i);if(e>-1)return new ig(new rg(o,l,t,u),null,e)}else if(a&q.IncludeAnonymous||!l.type.isAnonymous||lg(l)){let s;if(!(a&q.IgnoreMounts)&&(s=gh.get(l))&&!s.overlay)return new e(s.tree,u,t,o);let c=new e(l,u,t,o);return a&q.IncludeAnonymous||!c.type.isAnonymous?c:c.nextChild(n<0?l.children.length-1:0,n,r,i,a)}}}if(a&q.IncludeAnonymous||!o.type.isAnonymous||(t=o.index>=0?o.index+n:n<0?-1:o._parent._tree.children.length,!(o=o._parent)))return null}}get firstChild(){return this.nextChild(0,1,0,4)}get lastChild(){return this.nextChild(this._tree.children.length-1,-1,0,4)}childAfter(e){return this.nextChild(0,1,e,2)}childBefore(e){return this.nextChild(this._tree.children.length-1,-1,e,-2)}prop(e){return this._tree.prop(e)}enter(t,n,r=0){let i;if(!(r&q.IgnoreOverlays)&&(i=gh.get(this._tree))&&i.overlay){let a=t-this.from,o=r&q.EnterBracketed&&i.bracketed;for(let{from:t,to:r}of i.overlay)if((n>0||o?t<=a:t<a)&&(n<0||o?r>=a:r>a))return new e(i.tree,i.overlay[0].from+this.from,-1,this)}return this.nextChild(0,1,t,n,r)}nextSignificantParent(){let e=this;for(;e.type.isAnonymous&&e._parent;)e=e._parent;return e}get parent(){return this._parent?this._parent.nextSignificantParent():null}get nextSibling(){return this._parent&&this.index>=0?this._parent.nextChild(this.index+1,1,0,4):null}get prevSibling(){return this._parent&&this.index>=0?this._parent.nextChild(this.index-1,-1,0,4):null}get tree(){return this._tree}toTree(){return this._tree}toString(){return this._tree.toString()}};function tg(e,t,n,r){let i=e.cursor(),a=[];if(!i.firstChild())return a;if(n!=null){for(let e=!1;!e;)if(e=i.type.is(n),!i.nextSibling())return a}for(;;){if(r!=null&&i.type.is(r))return a;if(i.type.is(t)&&a.push(i.node),!i.nextSibling())return r==null?a:[]}}function ng(e,t,n=t.length-1){for(let r=e;n>=0;r=r.parent){if(!r)return!1;if(!r.type.isAnonymous){if(t[n]&&t[n]!=r.name)return!1;n--}}return!0}var rg=class{constructor(e,t,n,r){this.parent=e,this.buffer=t,this.index=n,this.start=r}},ig=class e extends Eh{get name(){return this.type.name}get from(){return this.context.start+this.context.buffer.buffer[this.index+1]}get to(){return this.context.start+this.context.buffer.buffer[this.index+2]}constructor(e,t,n){super(),this.context=e,this._parent=t,this.index=n,this.type=e.buffer.set.types[e.buffer.buffer[n]]}child(t,n,r){let{buffer:i}=this.context,a=i.findChild(this.index+4,i.buffer[this.index+3],t,n-this.context.start,r);return a<0?null:new e(this.context,this,a)}get firstChild(){return this.child(1,0,4)}get lastChild(){return this.child(-1,0,4)}childAfter(e){return this.child(1,e,2)}childBefore(e){return this.child(-1,e,-2)}prop(e){return this.type.prop(e)}enter(t,n,r=0){if(r&q.ExcludeBuffers)return null;let{buffer:i}=this.context,a=i.findChild(this.index+4,i.buffer[this.index+3],n>0?1:-1,t-this.context.start,n);return a<0?null:new e(this.context,this,a)}get parent(){return this._parent||this.context.parent.nextSignificantParent()}externalSibling(e){return this._parent?null:this.context.parent.nextChild(this.context.index+e,e,0,4)}get nextSibling(){let{buffer:t}=this.context,n=t.buffer[this.index+3];return n<(this._parent?t.buffer[this._parent.index+3]:t.buffer.length)?new e(this.context,this._parent,n):this.externalSibling(1)}get prevSibling(){let{buffer:t}=this.context,n=this._parent?this._parent.index+4:0;return this.index==n?this.externalSibling(-1):new e(this.context,this._parent,t.findChild(n,this.index,-1,0,4))}get tree(){return null}toTree(){let e=[],t=[],{buffer:n}=this.context,r=this.index+4,i=n.buffer[this.index+3];if(i>r){let a=n.buffer[this.index+1];e.push(n.slice(r,i,a)),t.push(0)}return new J(this.type,e,t,this.to-this.from)}toString(){return this.context.buffer.childString(this.index)}};function ag(e){if(!e.length)return null;let t=0,n=e[0];for(let r=1;r<e.length;r++){let i=e[r];(i.from>n.from||i.to<n.to)&&(n=i,t=r)}let r=n instanceof eg&&n.index<0?null:n.parent,i=e.slice();return r?i[t]=r:i.splice(t,1),new og(i,n)}var og=class{constructor(e,t){this.heads=e,this.node=t}get next(){return ag(this.heads)}};function sg(e,t,n){let r=e.resolveInner(t,n),i=null;for(let e=r instanceof eg?r:r.context.parent;e;e=e.parent)if(e.index<0){let a=e.parent;(i||=[r]).push(a.resolve(t,n)),e=a}else{let a=gh.get(e.tree);if(a&&a.overlay&&a.overlay[0].from<=t&&a.overlay[a.overlay.length-1].to>=t){let o=new eg(a.tree,a.overlay[0].from+e.from,-1,e);(i||=[r]).push(Th(o,t,n,!1))}}return i?ag(i):r}var cg=class{get name(){return this.type.name}constructor(e,t=0){if(this.buffer=null,this.stack=[],this.index=0,this.bufferNode=null,this.mode=t&~q.EnterBracketed,e instanceof eg)this.yieldNode(e);else{this._tree=e.context.parent,this.buffer=e.context;for(let t=e._parent;t;t=t._parent)this.stack.unshift(t.index);this.bufferNode=e,this.yieldBuf(e.index)}}yieldNode(e){return e?(this._tree=e,this.type=e.type,this.from=e.from,this.to=e.to,!0):!1}yieldBuf(e,t){this.index=e;let{start:n,buffer:r}=this.buffer;return this.type=t||r.set.types[r.buffer[e]],this.from=n+r.buffer[e+1],this.to=n+r.buffer[e+2],!0}yield(e){return e?e instanceof eg?(this.buffer=null,this.yieldNode(e)):(this.buffer=e.context,this.yieldBuf(e.index,e.type)):!1}toString(){return this.buffer?this.buffer.buffer.childString(this.index):this._tree.toString()}enterChild(e,t,n){if(!this.buffer)return this.yield(this._tree.nextChild(e<0?this._tree._tree.children.length-1:0,e,t,n,this.mode));let{buffer:r}=this.buffer,i=r.findChild(this.index+4,r.buffer[this.index+3],e,t-this.buffer.start,n);return i<0?!1:(this.stack.push(this.index),this.yieldBuf(i))}firstChild(){return this.enterChild(1,0,4)}lastChild(){return this.enterChild(-1,0,4)}childAfter(e){return this.enterChild(1,e,2)}childBefore(e){return this.enterChild(-1,e,-2)}enter(e,t,n=this.mode){return this.buffer?n&q.ExcludeBuffers?!1:this.enterChild(1,e,t):this.yield(this._tree.enter(e,t,n))}parent(){if(!this.buffer)return this.yieldNode(this.mode&q.IncludeAnonymous?this._tree._parent:this._tree.parent);if(this.stack.length)return this.yieldBuf(this.stack.pop());let e=this.mode&q.IncludeAnonymous?this.buffer.parent:this.buffer.parent.nextSignificantParent();return this.buffer=null,this.yieldNode(e)}sibling(e){if(!this.buffer)return this._tree._parent?this.yield(this._tree.index<0?null:this._tree._parent.nextChild(this._tree.index+e,e,0,4,this.mode)):!1;let{buffer:t}=this.buffer,n=this.stack.length-1;if(e<0){let e=n<0?0:this.stack[n]+4;if(this.index!=e)return this.yieldBuf(t.findChild(e,this.index,-1,0,4))}else{let e=t.buffer[this.index+3];if(e<(n<0?t.buffer.length:t.buffer[this.stack[n]+3]))return this.yieldBuf(e)}return n<0&&this.yield(this.buffer.parent.nextChild(this.buffer.index+e,e,0,4,this.mode))}nextSibling(){return this.sibling(1)}prevSibling(){return this.sibling(-1)}atLastNode(e){let t,n,{buffer:r}=this;if(r){if(e>0){if(this.index<r.buffer.buffer.length)return!1}else for(let e=0;e<this.index;e++)if(r.buffer.buffer[e+3]<this.index)return!1;({index:t,parent:n}=r)}else({index:t,_parent:n}=this._tree);for(;n;{index:t,_parent:n}=n)if(t>-1)for(let r=t+e,i=e<0?-1:n._tree.children.length;r!=i;r+=e){let e=n._tree.children[r];if(this.mode&q.IncludeAnonymous||e instanceof Ch||!e.type.isAnonymous||lg(e))return!1}return!0}move(e,t){if(t&&this.enterChild(e,0,4))return!0;for(;;){if(this.sibling(e))return!0;if(this.atLastNode(e)||!this.parent())return!1}}next(e=!0){return this.move(1,e)}prev(e=!0){return this.move(-1,e)}moveTo(e,t=0){for(;(this.from==this.to||(t<1?this.from>=e:this.from>e)||(t>-1?this.to<=e:this.to<e))&&this.parent(););for(;this.enterChild(1,e,t););return this}get node(){if(!this.buffer)return this._tree;let e=this.bufferNode,t=null,n=0;if(e&&e.context==this.buffer)e:for(let r=this.index,i=this.stack.length;i>=0;){for(let a=e;a;a=a._parent)if(a.index==r){if(r==this.index)return a;t=a,n=i+1;break e}r=this.stack[--i]}for(let e=n;e<this.stack.length;e++)t=new ig(this.buffer,t,this.stack[e]);return this.bufferNode=new ig(this.buffer,t,this.index)}get tree(){return this.buffer?null:this._tree._tree}iterate(e,t){for(let n=0;;){let r=!1;if(this.type.isAnonymous||e(this)!==!1){if(this.firstChild()){n++;continue}this.type.isAnonymous||(r=!0)}for(;;){if(r&&t&&t(this),r=this.type.isAnonymous,!n)return;if(this.nextSibling())break;this.parent(),n--,r=!0}}}matchContext(e){if(!this.buffer)return ng(this.node.parent,e);let{buffer:t}=this.buffer,{types:n}=t.set;for(let r=e.length-1,i=this.stack.length-1;r>=0;i--){if(i<0)return ng(this._tree,e,r);let a=n[t.buffer[this.stack[i]]];if(!a.isAnonymous){if(e[r]&&e[r]!=a.name)return!1;r--}}return!0}};function lg(e){return e.children.some(e=>e instanceof Ch||!e.type.isAnonymous||lg(e))}function ug(e){let{buffer:t,nodeSet:n,maxBufferLength:r=ph,reused:i=[],minRepeatType:a=n.types.length}=e,o=Array.isArray(t)?new Sh(t,t.length):t,s=n.types,c=0,l=0;function u(e,t,_,v,y,b){let{id:x,start:S,end:C,size:ee}=o;if(ee<0){if(o.next(),ee==-1){let t=i[x];_.push(t),v.push(S-e);return}if(ee==-3){c=x;return}if(ee==-4){l=x;return}throw RangeError(`Unrecognized record size: ${ee}`)}let te=s[x],w,T,ne=S-e;if(C-S<=r&&(T=h(o.pos-t,y))){let t=new Uint16Array(T.size-T.skip),r=o.pos-T.size,i=t.length;for(;o.pos>r;)i=g(T.start,t,i);w=new Ch(t,C-T.start,n),ne=T.start-e}else{let e=l,t=c,s=o.pos-ee;o.next();let h=[],g=[],_=x>=a?x:-1,v=0,y=C,T=e;for(;o.pos>s;)_>=0&&o.id==_&&o.size>=0?(o.end<=y-r&&(p(h,g,S,v,o.end,y,_,T,c),v=h.length,y=o.end,T=l),o.next()):b>2500?d(S,s,h,g):(_>=0&&o.size==-1&&i[o.id].type==n.types[_]&&(v<h.length&&p(h,g,S,v,o.end,y,_,T,c),v=h.length+1,y=o.start,T=l),u(S,s,h,g,_,b+1));if(_>=0&&v>0&&v<h.length&&p(h,g,S,v,S,y,_,T,c),h.reverse(),g.reverse(),_>-1&&v>0){let e=f(te);w=pg(te,h,g,0,h.length,0,C-S,e,e)}else w=m(te,h,g,C-S,e-C,t)}_.push(w),v.push(ne)}function d(e,t,i,a){let s=[],c=0,l=-1;for(;o.pos>t;){let{id:e,start:t,end:n,size:i}=o;if(i>4)o.next();else if(l>-1&&t<l)break;else l<0&&(l=n-r),s.push(e,t,n),c++,o.next()}if(c){let t=new Uint16Array(c*4),r=s[s.length-2];for(let e=s.length-3,n=0;e>=0;e-=3)t[n++]=s[e],t[n++]=s[e+1]-r,t[n++]=s[e+2]-r,t[n++]=n;i.push(new Ch(t,s[2]-r,n)),a.push(r-e)}}function f(e){return(t,n,r)=>{let i=0,a=t.length-1,o,s;if(a>=0&&(o=t[a])instanceof J){if(!a&&o.type==e&&o.length==r)return o;(s=o.prop(K.lookAhead))&&(i=n[a]+o.length+s-r)}let c=0;for(let e=0;e<t.length;e++)if(t[e]instanceof J){c=t[e].prop(K.contextHash)??0;break}return m(e,t,n,r,i,c)}}function p(e,t,r,i,a,o,s,c,l){let u=[],d=[];for(;e.length>i;)u.push(e.pop()),d.push(t.pop()+r-a);e.push(m(n.types[s],u,d,o-a,c-o,l)),t.push(a-r)}function m(e,t,n,r,i,a,o){if(a){let e=[K.contextHash,a];o=o?[e].concat(o):[e]}if(i>25){let e=[K.lookAhead,i];o=o?[e].concat(o):[e]}return new J(e,t,n,r,o)}function h(e,t){let n=o.fork(),i=0,s=0,c=0,l=n.end-r,u={size:0,start:0,skip:0};e:for(let r=n.pos-e;n.pos>r;){let e=n.size;if(n.id==t&&e>=0){u.size=i,u.start=s,u.skip=c,c+=4,i+=4,n.next();continue}let o=n.pos-e;if(e<0||o<r||n.start<l)break;let d=n.id>=a?4:0,f=n.start;for(n.next();n.pos>o;){if(n.size<0){if(n.size==-3||n.size==-4)d+=4;else break e}else n.id>=a&&(d+=4);n.next()}s=f,i+=e,c+=d}return(t<0||i==e)&&(u.size=i,u.start=s,u.skip=c),u.size>4?u:void 0}function g(e,t,n){let{id:r,start:i,end:s,size:u}=o;if(o.next(),u>=0&&r<a){let a=n;if(u>4){let r=o.pos-(u-4);for(;o.pos>r;)n=g(e,t,n)}t[--n]=a,t[--n]=s-e,t[--n]=i-e,t[--n]=r}else u==-3?c=r:u==-4&&(l=r);return n}let _=[],v=[];for(;o.pos>0;)u(e.start||0,e.bufferStart||0,_,v,-1,0);let y=e.length??(_.length?v[0]+_[0].length:0);return new J(s[e.topID],_.reverse(),v.reverse(),y)}var dg=new WeakMap;function fg(e,t){if(!e.isAnonymous||t instanceof Ch||t.type!=e)return 1;let n=dg.get(t);if(n==null){n=1;for(let r of t.children){if(r.type!=e||!(r instanceof J)){n=1;break}n+=fg(e,r)}dg.set(t,n)}return n}function pg(e,t,n,r,i,a,o,s,c){let l=0;for(let n=r;n<i;n++)l+=fg(e,t[n]);let u=Math.ceil(l*1.5/8),d=[],f=[];function p(t,n,r,i,o){for(let s=r;s<i;){let r=s,l=n[s],m=fg(e,t[s]);for(s++;s<i;s++){let n=fg(e,t[s]);if(m+n>=u)break;m+=n}if(s==r+1){if(m>u){let e=t[r];p(e.children,e.positions,0,e.children.length,n[r]+o);continue}d.push(t[r])}else{let i=n[s-1]+t[s-1].length-l;d.push(pg(e,t,n,r,s,l,i,null,c))}f.push(l+o-a)}}return p(t,n,r,i,0),(s||c)(d,f,o)}var mg=class e{constructor(e,t,n,r,i=!1,a=!1){this.from=e,this.to=t,this.tree=n,this.offset=r,this.open=!!i|(a?2:0)}get openStart(){return(this.open&1)>0}get openEnd(){return(this.open&2)>0}static addTree(t,n=[],r=!1){let i=[new e(0,t.length,t,0,!1,r)];for(let e of n)e.to>t.length&&i.push(e);return i}static applyChanges(t,n,r=128){if(!n.length)return t;let i=[],a=1,o=t.length?t[0]:null;for(let s=0,c=0,l=0;;s++){let u=s<n.length?n[s]:null,d=u?u.fromA:1e9;if(d-c>=r)for(;o&&o.from<d;){let n=o;if(c>=n.from||d<=n.to||l){let t=Math.max(n.from,c)-l,r=Math.min(n.to,d)-l;n=t>=r?null:new e(t,r,n.tree,n.offset+l,n.openStart||s>0,n.openEnd||!!u)}if(n&&i.push(n),o.to>d)break;o=a<t.length?t[a++]:null}if(!u)break;c=u.toA,l=u.toA-u.toB}return i}},hg=class{startParse(e,t,n){return typeof e==`string`&&(e=new gg(e)),n=n?n.length?n.map(e=>new hh(e.from,e.to)):[new hh(0,0)]:[new hh(0,e.length)],this.createParse(e,t||[],n)}parse(e,t,n){let r=this.startParse(e,t,n);for(;;){let e=r.advance();if(e)return e}}},gg=class{constructor(e){this.string=e}get length(){return this.string.length}chunk(e){return this.string.slice(e)}get lineChunks(){return!1}read(e,t){return this.string.slice(e,t)}};new K({perNode:!0});var _g=0,vg=class e{constructor(e,t,n,r){this.name=e,this.set=t,this.base=n,this.modified=r,this.id=_g++}toString(){let{name:e}=this;for(let t of this.modified)t.name&&(e=`${t.name}(${e})`);return e}static define(t,n){let r=typeof t==`string`?t:`?`;if(t instanceof e&&(n=t),n?.base)throw Error(`Can not derive from a modified tag`);let i=new e(r,[],null,[]);if(i.set.push(i),n)for(let e of n.set)i.set.push(e);return i}static defineModifier(e){let t=new bg(e);return e=>e.modified.indexOf(t)>-1?e:bg.get(e.base||e,e.modified.concat(t).sort((e,t)=>e.id-t.id))}},yg=0,bg=class e{constructor(e){this.name=e,this.instances=[],this.id=yg++}static get(t,n){if(!n.length)return t;let r=n[0].instances.find(e=>e.base==t&&xg(n,e.modified));if(r)return r;let i=[],a=new vg(t.name,i,t,n);for(let e of n)e.instances.push(a);let o=Sg(n);for(let n of t.set)if(!n.modified.length)for(let t of o)i.push(e.get(n,t));return a}};function xg(e,t){return e.length==t.length&&e.every((e,n)=>e==t[n])}function Sg(e){let t=[[]];for(let n=0;n<e.length;n++)for(let r=0,i=t.length;r<i;r++)t.push(t[r].concat(e[n]));return t.sort((e,t)=>t.length-e.length)}function Cg(e){let t=Object.create(null);for(let n in e){let r=e[n];Array.isArray(r)||(r=[r]);for(let e of n.split(` `))if(e){let n=[],i=2,a=e;for(let t=0;;){if(a==`...`&&t>0&&t+3==e.length){i=1;break}let r=/^"(?:[^"\\]|\\.)*?"|[^\/!]+/.exec(a);if(!r)throw RangeError(`Invalid path: `+e);if(n.push(r[0]==`*`?``:r[0][0]==`"`?JSON.parse(r[0]):r[0]),(t+=r[0].length)==e.length)break;let o=e[t++];if(t==e.length&&o==`!`){i=0;break}if(o!=`/`)throw RangeError(`Invalid path: `+e);a=e.slice(t)}let o=n.length-1,s=n[o];if(!s)throw RangeError(`Invalid path: `+e);t[s]=new Tg(r,i,o>0?n.slice(0,o):null).sort(t[s])}}return wg.add(t)}var wg=new K({combine(e,t){let n,r,i;for(;e||t;){if(!e||t&&e.depth<=t.depth?(i=t,t=t.next):(i=e,e=e.next),n&&n.mode==i.mode&&!i.context&&!n.context)continue;let a=new Tg(i.tags,i.mode,i.context);n?n.next=a:r=a,n=a}return r}}),Tg=class{constructor(e,t,n,r){this.tags=e,this.mode=t,this.context=n,this.next=r}get opaque(){return this.mode==0}get inherit(){return this.mode==1}sort(e){return!e||e.depth<this.depth?(this.next=e,this):(e.next=this.sort(e.next),e)}get depth(){return this.context?this.context.length:0}};Tg.empty=new Tg([],2,null);function Eg(e,t){let n=Object.create(null);for(let t of e)if(!Array.isArray(t.tag))n[t.tag.id]=t.class;else for(let e of t.tag)n[e.id]=t.class;let{scope:r,all:i=null}=t||{};return{style:e=>{let t=i;for(let r of e)for(let e of r.set){let r=n[e.id];if(r){t=t?t+` `+r:r;break}}return t},scope:r}}function e_(e,t){let n=null;for(let r of e){let e=r.style(t);e&&(n=n?n+` `+e:e)}return n}function t_(e,t,n,r=0,i=e.length){let a=new n_(r,Array.isArray(t)?t:[t],n);a.highlightRange(e.cursor(),r,i,``,a.highlighters),a.flush(i)}var n_=class{constructor(e,t,n){this.at=e,this.highlighters=t,this.span=n,this.class=``}startSpan(e,t){t!=this.class&&(this.flush(e),e>this.at&&(this.at=e),this.class=t)}flush(e){e>this.at&&this.class&&this.span(this.at,e,this.class)}highlightRange(e,t,n,r,i){let{type:a,from:o,to:s}=e;if(o>=n||s<=t)return;a.isTop&&(i=this.highlighters.filter(e=>!e.scope||e.scope(a)));let c=r,l=r_(e)||Tg.empty,u=e_(i,l.tags);if(u&&(c&&(c+=` `),c+=u,l.mode==1&&(r+=(r?` `:``)+u)),this.startSpan(Math.max(t,o),c),l.opaque)return;let d=e.tree&&e.tree.prop(K.mounted);if(d&&d.overlay){let a=e.node.enter(d.overlay[0].from+o,1),l=this.highlighters.filter(e=>!e.scope||e.scope(d.tree.type)),u=e.firstChild();for(let f=0,p=o;;f++){let m=f<d.overlay.length?d.overlay[f]:null,h=m?m.from+o:s,g=Math.max(t,p),_=Math.min(n,h);if(g<_&&u)for(;e.from<_&&(this.highlightRange(e,g,_,r,i),this.startSpan(Math.min(_,e.to),c),!(e.to>=h||!e.nextSibling())););if(!m||h>n)break;(p=m.to+o)>t&&(this.highlightRange(a.cursor(),Math.max(t,m.from+o),Math.min(n,p),``,l),this.startSpan(Math.min(n,p),c))}u&&e.parent()}else if(e.firstChild()){d&&(r=``);do if(!(e.to<=t)){if(e.from>=n)break;this.highlightRange(e,t,n,r,i),this.startSpan(Math.min(n,e.to),c)}while(e.nextSibling());e.parent()}}};function r_(e){let t=e.type.prop(wg);for(;t&&t.context&&!e.matchContext(t.context);)t=t.next;return t||null}var Y=vg.define,i_=Y(),a_=Y(),o_=Y(a_),s_=Y(a_),c_=Y(),l_=Y(c_),u_=Y(c_),d_=Y(),f_=Y(d_),p_=Y(),m_=Y(),h_=Y(),g_=Y(h_),__=Y(),X={comment:i_,lineComment:Y(i_),blockComment:Y(i_),docComment:Y(i_),name:a_,variableName:Y(a_),typeName:o_,tagName:Y(o_),propertyName:s_,attributeName:Y(s_),className:Y(a_),labelName:Y(a_),namespace:Y(a_),macroName:Y(a_),literal:c_,string:l_,docString:Y(l_),character:Y(l_),attributeValue:Y(l_),number:u_,integer:Y(u_),float:Y(u_),bool:Y(c_),regexp:Y(c_),escape:Y(c_),color:Y(c_),url:Y(c_),keyword:p_,self:Y(p_),null:Y(p_),atom:Y(p_),unit:Y(p_),modifier:Y(p_),operatorKeyword:Y(p_),controlKeyword:Y(p_),definitionKeyword:Y(p_),moduleKeyword:Y(p_),operator:m_,derefOperator:Y(m_),arithmeticOperator:Y(m_),logicOperator:Y(m_),bitwiseOperator:Y(m_),compareOperator:Y(m_),updateOperator:Y(m_),definitionOperator:Y(m_),typeOperator:Y(m_),controlOperator:Y(m_),punctuation:h_,separator:Y(h_),bracket:g_,angleBracket:Y(g_),squareBracket:Y(g_),paren:Y(g_),brace:Y(g_),content:d_,heading:f_,heading1:Y(f_),heading2:Y(f_),heading3:Y(f_),heading4:Y(f_),heading5:Y(f_),heading6:Y(f_),contentSeparator:Y(d_),list:Y(d_),quote:Y(d_),emphasis:Y(d_),strong:Y(d_),link:Y(d_),monospace:Y(d_),strikethrough:Y(d_),inserted:Y(),deleted:Y(),changed:Y(),invalid:Y(),meta:__,documentMeta:Y(__),annotation:Y(__),processingInstruction:Y(__),definition:vg.defineModifier(`definition`),constant:vg.defineModifier(`constant`),function:vg.defineModifier(`function`),standard:vg.defineModifier(`standard`),local:vg.defineModifier(`local`),special:vg.defineModifier(`special`)};for(let e in X){let t=X[e];t instanceof vg&&(t.name=e)}Eg([{tag:X.link,class:`tok-link`},{tag:X.heading,class:`tok-heading`},{tag:X.emphasis,class:`tok-emphasis`},{tag:X.strong,class:`tok-strong`},{tag:X.keyword,class:`tok-keyword`},{tag:X.atom,class:`tok-atom`},{tag:X.bool,class:`tok-bool`},{tag:X.url,class:`tok-url`},{tag:X.labelName,class:`tok-labelName`},{tag:X.inserted,class:`tok-inserted`},{tag:X.deleted,class:`tok-deleted`},{tag:X.literal,class:`tok-literal`},{tag:X.string,class:`tok-string`},{tag:X.number,class:`tok-number`},{tag:[X.regexp,X.escape,X.special(X.string)],class:`tok-string2`},{tag:X.variableName,class:`tok-variableName`},{tag:X.local(X.variableName),class:`tok-variableName tok-local`},{tag:X.definition(X.variableName),class:`tok-variableName tok-definition`},{tag:X.special(X.variableName),class:`tok-variableName2`},{tag:X.definition(X.propertyName),class:`tok-propertyName tok-definition`},{tag:X.typeName,class:`tok-typeName`},{tag:X.namespace,class:`tok-namespace`},{tag:X.className,class:`tok-className`},{tag:X.macroName,class:`tok-macroName`},{tag:X.propertyName,class:`tok-propertyName`},{tag:X.operator,class:`tok-operator`},{tag:X.comment,class:`tok-comment`},{tag:X.meta,class:`tok-meta`},{tag:X.invalid,class:`tok-invalid`},{tag:X.punctuation,class:`tok-punctuation`}]);var v_=new K;function y_(e){return k.define({combine:e?t=>t.concat(e):void 0})}var b_=new K,x_=class{constructor(e,t,n=[],r=``){this.data=e,this.name=r,M.prototype.hasOwnProperty(`tree`)||Object.defineProperty(M.prototype,"tree",{get(){return w_(this)}}),this.parser=t,this.extension=[o1.of(this),M.languageData.of((e,t,n)=>{let r=S_(e,t,n),i=r.type.prop(v_);if(!i)return[];let a=e.facet(i),o=r.type.prop(b_);if(o){let i=r.resolve(t-r.from,n);for(let t of o)if(t.test(i,e)){let n=e.facet(t.facet);return t.type==`replace`?n:n.concat(a)}}return a})].concat(n)}isActiveAt(e,t,n=-1){return S_(e,t,n).type.prop(v_)==this.data}findRegions(e){let t=e.facet(o1);if(t?.data==this.data)return[{from:0,to:e.doc.length}];if(!t||!t.allowsNesting)return[];let n=[],r=(e,t)=>{if(e.prop(v_)==this.data){n.push({from:t,to:t+e.length});return}let i=e.prop(K.mounted);if(i){if(i.tree.prop(v_)==this.data){if(i.overlay)for(let e of i.overlay)n.push({from:e.from+t,to:e.to+t});else n.push({from:t,to:t+e.length});return}if(i.overlay){let e=n.length;if(r(i.tree,i.overlay[0].from+t),n.length>e)return}}for(let n=0;n<e.children.length;n++){let i=e.children[n];i instanceof J&&r(i,e.positions[n]+t)}};return r(w_(e),0),n}get allowsNesting(){return!0}};x_.setState=A.define();function S_(e,t,n){let r=e.facet(o1),i=w_(e).topNode;if(!r||r.allowsNesting)for(let e=i;e;e=e.enter(t,n,q.ExcludeBuffers|q.EnterBracketed))e.type.isTop&&(i=e);return i}var C_=class e extends x_{constructor(e,t,n){super(e,t,[],n),this.parser=t}static define(t){let n=y_(t.languageData);return new e(n,t.parser.configure({props:[v_.add(e=>e.isTop?n:void 0)]}),t.name)}configure(t,n){return new e(this.data,this.parser.configure(t),n||this.name)}get allowsNesting(){return this.parser.hasWrappers()}};function w_(e){let t=e.field(x_.state,!1);return t?t.tree:J.empty}var T_=class{constructor(e){this.doc=e,this.cursorPos=0,this.string=``,this.cursor=e.iter()}get length(){return this.doc.length}syncTo(e){return this.string=this.cursor.next(e-this.cursorPos).value,this.cursorPos=e+this.string.length,this.cursorPos-this.string.length}chunk(e){return this.syncTo(e),this.string}get lineChunks(){return!0}read(e,t){let n=this.cursorPos-this.string.length;return e<n||t>=this.cursorPos?this.doc.sliceString(e,t):this.string.slice(e-n,t-n)}},E_=null,e1=class e{constructor(e,t,n=[],r,i,a,o,s){this.parser=e,this.state=t,this.fragments=n,this.tree=r,this.treeLen=i,this.viewport=a,this.skipped=o,this.scheduleOn=s,this.parse=null,this.tempSkipped=[]}static create(t,n,r){return new e(t,n,[],J.empty,0,r,[],null)}startParse(){return this.parser.startParse(new T_(this.state.doc),this.fragments)}work(e,t){return t!=null&&t>=this.state.doc.length&&(t=void 0),this.tree!=J.empty&&this.isDone(t??this.state.doc.length)?(this.takeTree(),!0):this.withContext(()=>{if(typeof e==`number`){let t=Date.now()+e;e=()=>Date.now()>t}for(this.parse||=this.startParse(),t!=null&&(this.parse.stoppedAt==null||this.parse.stoppedAt>t)&&t<this.state.doc.length&&this.parse.stopAt(t);;){let n=this.parse.advance();if(n){if(this.fragments=this.withoutTempSkipped(mg.addTree(n,this.fragments,this.parse.stoppedAt!=null)),this.treeLen=this.parse.stoppedAt??this.state.doc.length,this.tree=n,this.parse=null,this.treeLen<(t??this.state.doc.length))this.parse=this.startParse();else return!0}if(e())return!1}})}takeTree(){let e,t;this.parse&&(e=this.parse.parsedPos)>=this.treeLen&&((this.parse.stoppedAt==null||this.parse.stoppedAt>e)&&this.parse.stopAt(e),this.withContext(()=>{for(;!(t=this.parse.advance()););}),this.treeLen=e,this.tree=t,this.fragments=this.withoutTempSkipped(mg.addTree(this.tree,this.fragments,!0)),this.parse=null)}withContext(e){let t=E_;E_=this;try{return e()}finally{E_=t}}withoutTempSkipped(e){for(let t;t=this.tempSkipped.pop();)e=t1(e,t.from,t.to);return e}changes(t,n){let{fragments:r,tree:i,treeLen:a,viewport:o,skipped:s}=this;if(this.takeTree(),!t.empty){let e=[];if(t.iterChangedRanges((t,n,r,i)=>e.push({fromA:t,toA:n,fromB:r,toB:i})),r=mg.applyChanges(r,e),i=J.empty,a=0,o={from:t.mapPos(o.from,-1),to:t.mapPos(o.to,1)},this.skipped.length){s=[];for(let e of this.skipped){let n=t.mapPos(e.from,1),r=t.mapPos(e.to,-1);n<r&&s.push({from:n,to:r})}}}return new e(this.parser,n,r,i,a,o,s,this.scheduleOn)}updateViewport(e){if(this.viewport.from==e.from&&this.viewport.to==e.to)return!1;this.viewport=e;let t=this.skipped.length;for(let t=0;t<this.skipped.length;t++){let{from:n,to:r}=this.skipped[t];n<e.to&&r>e.from&&(this.fragments=t1(this.fragments,n,r),this.skipped.splice(t--,1))}return this.skipped.length>=t?!1:(this.reset(),!0)}reset(){this.parse&&=(this.takeTree(),null)}skipUntilInView(e,t){this.skipped.push({from:e,to:t})}static getSkippingParser(e){return new class extends hg{createParse(t,n,r){let i=r[0].from,a=r[r.length-1].to;return{parsedPos:i,advance(){let t=E_;if(t){for(let e of r)t.tempSkipped.push(e);e&&(t.scheduleOn=t.scheduleOn?Promise.all([t.scheduleOn,e]):e)}return this.parsedPos=a,new J(vh.none,[],[],a-i)},stoppedAt:null,stopAt(){}}}}}isDone(e){e=Math.min(e,this.state.doc.length);let t=this.fragments;return this.treeLen>=e&&t.length&&t[0].from==0&&t[0].to>=e}static get(){return E_}};function t1(e,t,n){return mg.applyChanges(e,[{fromA:t,toA:n,fromB:t,toB:n}])}var n1=class e{constructor(e){this.context=e,this.tree=e.tree}apply(t){if(!t.docChanged&&this.tree==this.context.tree)return this;let n=this.context.changes(t.changes,t.state),r=this.context.treeLen==t.startState.doc.length?void 0:Math.max(t.changes.mapPos(this.context.treeLen),n.viewport.to);return n.work(20,r)||n.takeTree(),new e(n)}static init(t){let n=Math.min(3e3,t.doc.length),r=e1.create(t.facet(o1).parser,t,{from:0,to:n});return r.work(20,n)||r.takeTree(),new e(r)}};x_.state=rt.define({create:n1.init,update(e,t){for(let e of t.effects)if(e.is(x_.setState))return e.value;return t.startState.facet(o1)==t.state.facet(o1)?e.apply(t):n1.init(t.state)}});var r1=e=>{let t=setTimeout(()=>e(),500);return()=>clearTimeout(t)};typeof requestIdleCallback<`u`&&(r1=e=>{let t=-1,n=setTimeout(()=>{t=requestIdleCallback(e,{timeout:400})},100);return()=>t<0?clearTimeout(n):cancelIdleCallback(t)});var i1=typeof navigator<`u`&&navigator.scheduling?.isInputPending?()=>navigator.scheduling.isInputPending():null,a1=os.fromClass(class{constructor(e){this.view=e,this.working=null,this.workScheduled=0,this.chunkEnd=-1,this.chunkBudget=-1,this.work=this.work.bind(this),this.scheduleWork()}update(e){let t=this.view.state.field(x_.state).context;(t.updateViewport(e.view.viewport)||this.view.viewport.to>t.treeLen)&&this.scheduleWork(),(e.docChanged||e.selectionSet)&&(this.view.hasFocus&&(this.chunkBudget+=50),this.scheduleWork()),this.checkAsyncSchedule(t)}scheduleWork(){if(this.working)return;let{state:e}=this.view,t=e.field(x_.state);t.tree==t.context.tree&&t.context.isDone(e.doc.length)||(this.working=r1(this.work))}work(e){this.working=null;let t=Date.now();if(this.chunkEnd<t&&(this.chunkEnd<0||this.view.hasFocus)&&(this.chunkEnd=t+3e4,this.chunkBudget=3e3),this.chunkBudget<=0)return;let{state:n,viewport:{to:r}}=this.view,i=n.field(x_.state);if(i.tree==i.context.tree&&i.context.isDone(r+1e5))return;let a=Date.now()+Math.min(this.chunkBudget,100,e&&!i1?Math.max(25,e.timeRemaining()-5):1e9),o=i.context.treeLen<r&&n.doc.length>r+1e3,s=i.context.work(()=>i1&&i1()||Date.now()>a,r+(o?0:1e5));this.chunkBudget-=Date.now()-t,(s||this.chunkBudget<=0)&&(i.context.takeTree(),this.view.dispatch({effects:x_.setState.of(new n1(i.context))})),this.chunkBudget>0&&(!s||o)&&this.scheduleWork(),this.checkAsyncSchedule(i.context)}checkAsyncSchedule(e){e.scheduleOn&&=(this.workScheduled++,e.scheduleOn.then(()=>this.scheduleWork()).catch(e=>ns(this.view.state,e)).then(()=>this.workScheduled--),null)}destroy(){this.working&&this.working()}isWorking(){return!!(this.working||this.workScheduled>0)}},{eventHandlers:{focus(){this.scheduleWork()}}}),o1=k.define({combine(e){return e.length?e[0]:null},enables:e=>[x_.state,a1,G.contentAttributes.compute([e],t=>{let n=t.facet(e);return n&&n.name?{"data-language":n.name}:{}})]}),s1=class{constructor(e,t=[]){this.language=e,this.support=t,this.extension=[e,t]}},c1=k.define(),l1=k.define({combine:e=>{if(!e.length)return`  `;let t=e[0];if(!t||/\S/.test(t)||Array.from(t).some(e=>e!=t[0]))throw Error(`Invalid indent unit: `+JSON.stringify(e[0]));return t}});function u1(e){let t=e.facet(l1);return t.charCodeAt(0)==9?e.tabSize*t.length:t.length}function d1(e,t){let n=``,r=e.tabSize,i=e.facet(l1)[0];if(i==`	`){for(;t>=r;)n+=`	`,t-=r;i=` `}for(let e=0;e<t;e++)n+=i;return n}function f1(e,t){e instanceof M&&(e=new p1(e));for(let n of e.state.facet(c1)){let r=n(e,t);if(r!==void 0)return r}let n=w_(e.state);return n.length>=t?h1(e,n,t):null}var p1=class{constructor(e,t={}){this.state=e,this.options=t,this.unit=u1(e)}lineAt(e,t=1){let n=this.state.doc.lineAt(e),{simulateBreak:r,simulateDoubleBreak:i}=this.options;return r!=null&&r>=n.from&&r<=n.to?i&&r==e?{text:``,from:e}:(t<0?r<e:r<=e)?{text:n.text.slice(r-n.from),from:r}:{text:n.text.slice(0,r-n.from),from:n.from}:n}textAfterPos(e,t=1){if(this.options.simulateDoubleBreak&&e==this.options.simulateBreak)return``;let{text:n,from:r}=this.lineAt(e,t);return n.slice(e-r,Math.min(n.length,e+100-r))}column(e,t=1){let{text:n,from:r}=this.lineAt(e,t),i=this.countColumn(n,e-r),a=this.options.overrideIndentation?this.options.overrideIndentation(r):-1;return a>-1&&(i+=a-this.countColumn(n,n.search(/\S|$/))),i}countColumn(e,t=e.length){return rr(e,this.state.tabSize,t)}lineIndent(e,t=1){let{text:n,from:r}=this.lineAt(e,t),i=this.options.overrideIndentation;if(i){let e=i(r);if(e>-1)return e}return this.countColumn(n,n.search(/\S|$/))}get simulatedBreak(){return this.options.simulateBreak||null}},m1=new K;function h1(e,t,n){let r=t.resolveStack(n),i=t.resolveInner(n,-1).resolve(n,0).enterUnfinishedNodesBefore(n);if(i!=r.node){let e=[];for(let t=i;t&&!(t.from<r.node.from||t.to>r.node.to||t.from==r.node.from&&t.type==r.node.type);t=t.parent)e.push(t);for(let t=e.length-1;t>=0;t--)r={node:e[t],next:r}}return g1(r,e,n)}function g1(e,t,n){for(let r=e;r;r=r.next){let e=_1(r.node);if(e)return e(y1.create(t,n,r))}return 0}function _1(e){let t=e.type.prop(m1);if(t)return t;let n=e.firstChild,r;if(n&&(r=n.type.prop(K.closedBy))){let t=e.lastChild,n=t&&r.indexOf(t.name)>-1;return e=>S1(e,!0,1,void 0,n&&!(e.pos==e.options.simulateBreak&&e.options.simulateDoubleBreak)?t.from:void 0)}return e.parent==null?v1:null}function v1(){return 0}var y1=class e extends p1{constructor(e,t,n){super(e.state,e.options),this.base=e,this.pos=t,this.context=n}get node(){return this.context.node}static create(t,n,r){return new e(t,n,r)}get textAfter(){return this.textAfterPos(this.pos)}get baseIndent(){return this.baseIndentFor(this.node)}baseIndentFor(e){let t=this.state.doc.lineAt(e.from);for(;;){let n=e.resolve(t.from);for(;n.parent&&n.parent.from==n.from;)n=n.parent;if(b1(n,e))break;t=this.state.doc.lineAt(n.from)}return this.lineIndent(t.from)}continue(){return g1(this.context.next,this.base,this.pos)}};function b1(e,t){for(let n=t;n;n=n.parent)if(e==n)return!0;return!1}function x1(e){let t=e.node,n=t.childAfter(t.from),r=t.lastChild;if(!n)return null;let i=e.options.simulateBreak,a=e.state.doc.lineAt(n.from),o=i==null||i<=a.from?a.to:Math.min(a.to,i);for(let e=n.to;;){let i=t.childAfter(e);if(!i||i==r)return null;if(!i.type.isSkipped){if(i.from>=o)return null;let e=/^ */.exec(a.text.slice(n.to-a.from))[0].length;return{from:n.from,to:n.to+e}}e=i.to}}function S1(e,t,n,r,i){let a=e.textAfter,o=a.match(/^\s*/)[0].length,s=r&&a.slice(o,o+r.length)==r||i==e.pos+o,c=t?x1(e):null;return c?s?e.column(c.from):e.column(c.to):e.baseIndent+(s?0:e.unit*n)}var C1=e=>e.baseIndent;function w1({except:e,units:t=1}={}){return n=>{let r=e&&e.test(n.textAfter);return n.baseIndent+(r?0:t*n.unit)}}var T1=new K,E1=class e{constructor(e,t){this.specs=e;let n;function r(e){let t=lr.newName();return(n||=Object.create(null))[`.`+t]=e,t}let i=typeof t.all==`string`?t.all:t.all?r(t.all):void 0,a=t.scope;this.scope=a instanceof x_?e=>e.prop(v_)==a.data:a?e=>e==a:void 0,this.style=Eg(e.map(e=>({tag:e.tag,class:e.class||r(Object.assign({},e,{tag:null}))})),{all:i}).style,this.module=n?new lr(n):null,this.themeType=t.themeType}static define(t,n){return new e(t,n||{})}},e0=k.define(),t0=k.define({combine(e){return e.length?[e[0]]:null}});function n0(e){let t=e.facet(e0);return t.length?t:e.facet(t0)}function r0(e,t){let n=[a0],r;return e instanceof E1&&(e.module&&n.push(G.styleModule.of(e.module)),r=e.themeType),t?.fallback?n.push(t0.of(e)):r?n.push(e0.computeN([G.darkTheme],t=>t.facet(G.darkTheme)==(r==`dark`)?[e]:[])):n.push(e0.of(e)),n}var i0=class{constructor(e){this.markCache=Object.create(null),this.tree=w_(e.state),this.decorations=this.buildDeco(e,n0(e.state)),this.decoratedTo=e.viewport.to}update(e){let t=w_(e.state),n=n0(e.state),r=n!=n0(e.startState),{viewport:i}=e.view,a=e.changes.mapPos(this.decoratedTo,1);t.length<i.to&&!r&&t.type==this.tree.type&&a>=i.to?(this.decorations=this.decorations.map(e.changes),this.decoratedTo=a):(t!=this.tree||e.viewportChanged||r)&&(this.tree=t,this.decorations=this.buildDeco(e.view,n),this.decoratedTo=i.to)}buildDeco(e,t){if(!t||!this.tree.length)return R.none;let n=new yn;for(let{from:r,to:i}of e.visibleRanges)t_(this.tree,t,(e,t,r)=>{n.add(e,t,this.markCache[r]||(this.markCache[r]=R.mark({class:r})))},r,i);return n.finish()}},a0=ot.high(os.fromClass(i0,{decorations:e=>e.decorations}));X.meta,X.link,X.heading,X.emphasis,X.strong,X.strikethrough,X.keyword,X.atom,X.bool,X.url,X.contentSeparator,X.labelName,X.literal,X.inserted,X.string,X.deleted,X.regexp,X.escape,X.string,X.variableName,X.variableName,X.typeName,X.namespace,X.className,X.variableName,X.macroName,X.propertyName,X.comment,X.invalid;var o0=1e4,s0=`()[]{}`,c0=new K;function l0(e,t,n){let r=e.prop(t<0?K.openedBy:K.closedBy);if(r)return r;if(e.name.length==1){let r=n.indexOf(e.name);if(r>-1&&r%2==+(t<0))return[n[r+t]]}return null}function u0(e){let t=e.type.prop(c0);return t?t(e.node):e}function d0(e,t,n,r={}){let i=r.maxScanDistance||o0,a=r.brackets||s0,o=w_(e),s=o.resolveInner(t,n);for(let r=s;r;r=r.parent){let i=l0(r.type,n,a);if(i&&r.from<r.to){let o=u0(r);if(o&&(n>0?t>=o.from&&t<o.to:t>o.from&&t<=o.to))return f0(e,t,n,r,o,i,a)}}return p0(e,t,n,o,s.type,i,a)}function f0(e,t,n,r,i,a,o){let s=r.parent,c={from:i.from,to:i.to},l=0,u=s?.cursor();if(u&&(n<0?u.childBefore(r.from):u.childAfter(r.to)))do if(n<0?u.to<=r.from:u.from>=r.to){if(l==0&&a.indexOf(u.type.name)>-1&&u.from<u.to){let e=u0(u);return{start:c,end:e?{from:e.from,to:e.to}:void 0,matched:!0}}if(l0(u.type,n,o))l++;else if(l0(u.type,-n,o)){if(l==0){let e=u0(u);return{start:c,end:e&&e.from<e.to?{from:e.from,to:e.to}:void 0,matched:!1}}l--}}while(n<0?u.prevSibling():u.nextSibling());return{start:c,matched:!1}}function p0(e,t,n,r,i,a,o){if(n<0?!t:t==e.doc.length)return null;let s=n<0?e.sliceDoc(t-1,t):e.sliceDoc(t,t+1),c=o.indexOf(s);if(c<0||c%2==0!=n>0)return null;let l={from:n<0?t-1:t,to:n>0?t+1:t},u=e.doc.iterRange(t,n>0?e.doc.length:0),d=0;for(let e=0;!u.next().done&&e<=a;){let a=u.value;n<0&&(e+=a.length);let s=t+e*n;for(let e=n>0?0:a.length-1,t=n>0?a.length:-1;e!=t;e+=n){let t=o.indexOf(a[e]);if(!(t<0||r.resolveInner(s+e,1).type!=i)){if(t%2==0==n>0)d++;else if(d==1)return{start:l,end:{from:s+e,to:s+e+1},matched:t>>1==c>>1};else d--}}n>0&&(e+=a.length)}return u.done?{start:l,matched:!1}:null}var m0=Object.create(null),h0=[vh.none],g0=[],_0=Object.create(null),v0=Object.create(null);for(let[e,t]of[[`variable`,`variableName`],[`variable-2`,`variableName.special`],[`string-2`,`string.special`],[`def`,`variableName.definition`],[`tag`,`tagName`],[`attribute`,`attributeName`],[`type`,`typeName`],[`builtin`,`variableName.standard`],[`qualifier`,`modifier`],[`error`,`invalid`],[`header`,`heading`],[`property`,`propertyName`]])v0[e]=b0(m0,t);function y0(e,t){g0.indexOf(e)>-1||(g0.push(e),console.warn(t))}function b0(e,t){let n=[];for(let r of t.split(` `)){let t=[];for(let n of r.split(`.`)){let r=e[n]||X[n];r?typeof r==`function`?t.length?t=t.map(r):y0(n,`Modifier ${n} used at start of tag`):t.length?y0(n,`Tag ${n} used as modifier`):t=Array.isArray(r)?r:[r]:y0(n,`Unknown highlighting tag ${n}`)}for(let e of t)n.push(e)}if(!n.length)return 0;let r=t.replace(/ /g,`_`),i=r+` `+n.map(e=>e.id),a=_0[i];if(a)return a.id;let o=_0[i]=vh.define({id:h0.length,name:r,props:[Cg({[r]:n})]});return h0.push(o),o.id}B.RTL,B.LTR;var x0=e=>{let{state:t}=e,n=t.doc.lineAt(t.selection.main.from),r=E0(e.state,n.from);return r.line?C0(e):r.block?T0(e):!1};function S0(e,t){return({state:n,dispatch:r})=>{if(n.readOnly)return!1;let i=e(t,n);return i?(r(n.update(i)),!0):!1}}var C0=S0(function(e,t,n=t.selection.ranges){let r=[],i=-1;e:for(let{from:e,to:a}of n){let n=r.length,o=1e9,s;for(let n=e;n<=a;){let c=t.doc.lineAt(n);if(s==null&&!(s=E0(t,c.from).line))continue e;if(c.from>i&&(e==a||a>c.from)){i=c.from;let e=/^\s*/.exec(c.text)[0].length,t=e==c.length,n=c.text.slice(e,e+s.length)==s?e:-1;e<c.text.length&&e<o&&(o=e),r.push({line:c,comment:n,token:s,indent:e,empty:t,single:!1})}n=c.to+1}if(o<1e9)for(let e=n;e<r.length;e++)r[e].indent<r[e].line.text.length&&(r[e].indent=o);r.length==n+1&&(r[n].single=!0)}if(e!=2&&r.some(e=>e.comment<0&&(!e.empty||e.single))){let e=[];for(let{line:t,token:n,indent:i,empty:a,single:o}of r)(o||!a)&&e.push({from:t.from+i,insert:n+` `});let n=t.changes(e);return{changes:n,selection:t.selection.map(n,1)}}if(e!=1&&r.some(e=>e.comment>=0)){let e=[];for(let{line:t,comment:n,token:i}of r)if(n>=0){let r=t.from+n,a=r+i.length;t.text[a-t.from]==` `&&a++,e.push({from:r,to:a})}return{changes:e}}return null},0),w0=S0(rv,0),T0=S0((e,t)=>rv(e,t,nv(t)),0);function E0(e,t){let n=e.languageDataAt(`commentTokens`,t,1);return n.length?n[0]:{}}var ev=50;function tv(e,{open:t,close:n},r,i){let a=e.sliceDoc(r-ev,r),o=e.sliceDoc(i,i+ev),s=/\s*$/.exec(a)[0].length,c=/^\s*/.exec(o)[0].length,l=a.length-s,u,d;if(a.slice(l-t.length,l)==t&&o.slice(c,c+n.length)==n)return{open:{pos:r-s,margin:s&&1},close:{pos:i+c,margin:c&&1}};i-r<=100?u=d=e.sliceDoc(r,i):(u=e.sliceDoc(r,r+ev),d=e.sliceDoc(i-ev,i));let f=/^\s*/.exec(u)[0].length,p=/\s*$/.exec(d)[0].length,m=d.length-p-n.length;return u.slice(f,f+t.length)==t&&d.slice(m,m+n.length)==n?{open:{pos:r+f+t.length,margin:+!!/\s/.test(u.charAt(f+t.length))},close:{pos:i-p-n.length,margin:+!!/\s/.test(d.charAt(m-1))}}:null}function nv(e){let t=[];for(let n of e.selection.ranges){let r=e.doc.lineAt(n.from),i=n.to<=r.to?r:e.doc.lineAt(n.to);i.from>r.from&&i.from==n.to&&(i=n.to==r.to+1?r:e.doc.lineAt(n.to-1));let a=t.length-1;a>=0&&t[a].to>r.from?t[a].to=i.to:t.push({from:r.from+/^\s*/.exec(r.text)[0].length,to:i.to})}return t}function rv(e,t,n=t.selection.ranges){let r=n.map(e=>E0(t,e.from).block);if(!r.every(e=>e))return null;let i=n.map((e,n)=>tv(t,r[n],e.from,e.to));if(e!=2&&!i.every(e=>e))return{changes:t.changes(n.map((e,t)=>i[t]?[]:[{from:e.from,insert:r[t].open+` `},{from:e.to,insert:` `+r[t].close}]))};if(e!=1&&i.some(e=>e)){let e=[];for(let t=0,n;t<i.length;t++)if(n=i[t]){let i=r[t],{open:a,close:o}=n;e.push({from:a.pos-i.open.length,to:a.pos+a.margin},{from:o.pos-o.margin,to:o.pos+i.close.length})}return{changes:e}}return null}var iv=xt.define(),av=xt.define(),ov=k.define(),sv=k.define({combine(e){return dn(e,{minDepth:100,newGroupDelay:500,joinToEvent:(e,t)=>t},{minDepth:Math.max,newGroupDelay:Math.min,joinToEvent:(e,t)=>(n,r)=>e(n,r)||t(n,r)})}}),cv=rt.define({create(){return Ev.empty},update(e,t){let n=t.state.facet(sv),r=t.annotation(iv);if(r){let i=hv.fromTransaction(t,r.selection),a=r.side,o=a==0?e.undone:e.done;return o=i?gv(o,o.length,n.minDepth,i):xv(o,t.startState.selection),new Ev(a==0?r.rest:o,a==0?o:r.rest)}let i=t.annotation(av);if((i==`full`||i==`before`)&&(e=e.isolate()),t.annotation(j.addToHistory)===!1)return t.changes.empty?e:e.addMapping(t.changes.desc);let a=hv.fromTransaction(t),o=t.annotation(j.time),s=t.annotation(j.userEvent);return a?e=e.addChanges(a,o,s,n,t):t.selection&&(e=e.addSelection(t.startState.selection,o,s,n.newGroupDelay)),(i==`full`||i==`after`)&&(e=e.isolate()),e},toJSON(e){return{done:e.done.map(e=>e.toJSON()),undone:e.undone.map(e=>e.toJSON())}},fromJSON(e){return new Ev(e.done.map(hv.fromJSON),e.undone.map(hv.fromJSON))}});function lv(e={}){return[cv,sv.of(e),G.domEventHandlers({beforeinput(e,t){let n=e.inputType==`historyUndo`?dv:e.inputType==`historyRedo`?fv:null;return n?(e.preventDefault(),n(t)):!1}})]}function uv(e,t){return function({state:n,dispatch:r}){if(!t&&n.readOnly)return!1;let i=n.field(cv,!1);if(!i)return!1;let a=i.pop(e,n,t);return a?(r(a),!0):!1}}var dv=uv(0,!1),fv=uv(1,!1),pv=uv(0,!0),mv=uv(1,!0),hv=class e{constructor(e,t,n,r,i){this.changes=e,this.effects=t,this.mapped=n,this.startSelection=r,this.selectionsAfter=i}setSelAfter(t){return new e(this.changes,this.effects,this.mapped,this.startSelection,t)}toJSON(){return{changes:this.changes?.toJSON(),mapped:this.mapped?.toJSON(),startSelection:this.startSelection?.toJSON(),selectionsAfter:this.selectionsAfter.map(e=>e.toJSON())}}static fromJSON(t){return new e(t.changes&&he.fromJSON(t.changes),[],t.mapped&&me.fromJSON(t.mapped),t.startSelection&&O.fromJSON(t.startSelection),t.selectionsAfter.map(O.fromJSON))}static fromTransaction(t,n){let r=Z;for(let e of t.startState.facet(ov)){let n=e(t);n.length&&(r=r.concat(n))}return!r.length&&t.changes.empty?null:new e(t.changes.invert(t.startState.doc),r,void 0,n||t.startState.selection,Z)}static selection(t){return new e(void 0,Z,void 0,void 0,t)}};function gv(e,t,n,r){let i=t+1>n+20?t-n-1:0,a=e.slice(i,t);return a.push(r),a}function _v(e,t){let n=[],r=!1;return e.iterChangedRanges((e,t)=>n.push(e,t)),t.iterChangedRanges((e,t,i,a)=>{for(let e=0;e<n.length;){let t=n[e++],o=n[e++];a>=t&&i<=o&&(r=!0)}}),r}function vv(e,t){return e.ranges.length==t.ranges.length&&e.ranges.filter((e,n)=>e.empty!=t.ranges[n].empty).length===0}function yv(e,t){return e.length?t.length?e.concat(t):e:t}var Z=[],bv=200;function xv(e,t){if(e.length){let n=e[e.length-1],r=n.selectionsAfter.slice(Math.max(0,n.selectionsAfter.length-bv));return r.length&&r[r.length-1].eq(t)?e:(r.push(t),gv(e,e.length-1,1e9,n.setSelAfter(r)))}return[hv.selection([t])]}function Sv(e){let t=e[e.length-1],n=e.slice();return n[e.length-1]=t.setSelAfter(t.selectionsAfter.slice(0,t.selectionsAfter.length-1)),n}function Cv(e,t){if(!e.length)return e;let n=e.length,r=Z;for(;n;){let i=wv(e[n-1],t,r);if(i.changes&&!i.changes.empty||i.effects.length){let t=e.slice(0,n);return t[n-1]=i,t}t=i.mapped,n--,r=i.selectionsAfter}return r.length?[hv.selection(r)]:Z}function wv(e,t,n){let r=yv(e.selectionsAfter.length?e.selectionsAfter.map(e=>e.map(t)):Z,n);if(!e.changes)return hv.selection(r);let i=e.changes.map(t),a=t.mapDesc(e.changes,!0),o=e.mapped?e.mapped.composeDesc(a):a;return new hv(i,A.mapEffects(e.effects,t),o,e.startSelection.map(a),r)}var Tv=/^(input\.type|delete)($|\.)/,Ev=class e{constructor(e,t,n=0,r=void 0){this.done=e,this.undone=t,this.prevTime=n,this.prevUserEvent=r}isolate(){return this.prevTime?new e(this.done,this.undone):this}addChanges(t,n,r,i,a){let o=this.done,s=o[o.length-1];return o=s&&s.changes&&!s.changes.empty&&t.changes&&(!r||Tv.test(r))&&(!s.selectionsAfter.length&&n-this.prevTime<i.newGroupDelay&&i.joinToEvent(a,_v(s.changes,t.changes))||r==`input.type.compose`)?gv(o,o.length-1,i.minDepth,new hv(t.changes.compose(s.changes),yv(A.mapEffects(t.effects,s.changes),s.effects),s.mapped,s.startSelection,Z)):gv(o,o.length,i.minDepth,t),new e(o,Z,n,r)}addSelection(t,n,r,i){let a=this.done.length?this.done[this.done.length-1].selectionsAfter:Z;return a.length>0&&n-this.prevTime<i&&r==this.prevUserEvent&&r&&/^select($|\.)/.test(r)&&vv(a[a.length-1],t)?this:new e(xv(this.done,t),this.undone,n,r)}addMapping(t){return new e(Cv(this.done,t),Cv(this.undone,t),this.prevTime,this.prevUserEvent)}pop(e,t,n){let r=e==0?this.done:this.undone;if(r.length==0)return null;let i=r[r.length-1],a=i.selectionsAfter[0]||(i.startSelection?i.startSelection.map(i.changes.invertedDesc,1):t.selection);if(n&&i.selectionsAfter.length)return t.update({selection:i.selectionsAfter[i.selectionsAfter.length-1],annotations:iv.of({side:e,rest:Sv(r),selection:a}),userEvent:e==0?`select.undo`:`select.redo`,scrollIntoView:!0});if(i.changes){let n=r.length==1?Z:r.slice(0,r.length-1);return i.mapped&&(n=Cv(n,i.mapped)),t.update({changes:i.changes,selection:i.startSelection,effects:i.effects,annotations:iv.of({side:e,rest:n,selection:a}),filter:!1,userEvent:e==0?`undo`:`redo`,scrollIntoView:!0})}return null}};Ev.empty=new Ev(Z,Z);var ey=[{key:`Mod-z`,run:dv,preventDefault:!0},{key:`Mod-y`,mac:`Mod-Shift-z`,run:fv,preventDefault:!0},{linux:`Ctrl-Shift-z`,run:fv,preventDefault:!0},{key:`Mod-u`,run:pv,preventDefault:!0},{key:`Alt-u`,mac:`Mod-Shift-u`,run:mv,preventDefault:!0}];function ty(e,t){return O.create(e.ranges.map(t),e.mainIndex)}function ny(e,t){return e.update({selection:t,scrollIntoView:!0,userEvent:`select`})}function ry({state:e,dispatch:t},n){let r=ty(e.selection,n);return!r.eq(e.selection,!0)&&(t(ny(e,r)),!0)}function iy(e,t){return O.cursor(t?e.to:e.from)}function ay(e,t){return ry(e,n=>n.empty?e.moveByChar(n,t):iy(n,t))}function Q(e){return e.textDirectionAt(e.state.selection.main.head)==B.LTR}var oy=e=>ay(e,!Q(e)),sy=e=>ay(e,Q(e));function cy(e,t){return ry(e,n=>n.empty?e.moveByGroup(n,t):iy(n,t))}var ly=e=>cy(e,!Q(e)),uy=e=>cy(e,Q(e));function dy(e,t,n){if(t.type.prop(n))return!0;let r=t.to-t.from;return r&&(r>2||/[^\s,.;:]/.test(e.sliceDoc(t.from,t.to)))||t.firstChild}function fy(e,t,n){let r=w_(e).resolveInner(t.head),i=n?K.closedBy:K.openedBy;for(let a=t.head;;){let t=n?r.childAfter(a):r.childBefore(a);if(!t)break;dy(e,t,i)?r=t:a=n?t.to:t.from}let a=r.type.prop(i),o,s;return s=a&&(o=n?d0(e,r.from,1):d0(e,r.to,-1))&&o.matched?n?o.end.to:o.end.from:n?r.to:r.from,O.cursor(s,n?-1:1)}var py=e=>ry(e,t=>fy(e.state,t,!Q(e))),my=e=>ry(e,t=>fy(e.state,t,Q(e)));function hy(e,t){return ry(e,n=>{if(!n.empty)return iy(n,t);let r=e.moveVertically(n,t);return r.head==n.head?e.moveToLineBoundary(n,t):r})}var gy=e=>hy(e,!1),_y=e=>hy(e,!0);function vy(e){let t=e.scrollDOM.clientHeight<e.scrollDOM.scrollHeight-2,n=0,r=0,i;if(t){for(let t of e.state.facet(G.scrollMargins)){let i=t(e);i?.top&&(n=Math.max(i?.top,n)),i?.bottom&&(r=Math.max(i?.bottom,r))}i=e.scrollDOM.clientHeight-n-r}else i=(e.dom.ownerDocument.defaultView||window).innerHeight;return{marginTop:n,marginBottom:r,selfScroll:t,height:Math.max(e.defaultLineHeight,i-5)}}function yy(e,t){let n=vy(e),{state:r}=e,i=ty(r.selection,r=>r.empty?e.moveVertically(r,t,n.height):iy(r,t)),a;if(i.eq(r.selection))return!1;if(n.selfScroll){let t=e.coordsAtPos(r.selection.main.head),o=e.scrollDOM.getBoundingClientRect(),s=o.top+n.marginTop,c=o.bottom-n.marginBottom;t&&t.top>s&&t.bottom<c&&(a=G.scrollIntoView(i.main.head,{y:`start`,yMargin:t.top-s}))}return e.dispatch(ny(r,i),{effects:a}),!0}var by=e=>yy(e,!1),xy=e=>yy(e,!0);function Sy(e,t,n){let r=e.lineBlockAt(t.head),i=e.moveToLineBoundary(t,n);if(i.head==t.head&&i.head!=(n?r.to:r.from)&&(i=e.moveToLineBoundary(t,n,!1)),!n&&i.head==r.from&&r.length){let n=/^\s*/.exec(e.state.sliceDoc(r.from,Math.min(r.from+100,r.to)))[0].length;n&&t.head!=r.from+n&&(i=O.cursor(r.from+n))}return i}var Cy=e=>ry(e,t=>Sy(e,t,!0)),wy=e=>ry(e,t=>Sy(e,t,!1)),Ty=e=>ry(e,t=>Sy(e,t,!Q(e))),Ey=e=>ry(e,t=>Sy(e,t,Q(e))),e2=e=>ry(e,t=>e.moveToLineBoundary(t,!1,!1)),t2=e=>ry(e,t=>e.moveToLineBoundary(t,!0,!1));function n2(e,t,n){let r=!1,i=ty(e.selection,t=>{let i=d0(e,t.head,-1)||d0(e,t.head,1)||t.head>0&&d0(e,t.head-1,1)||t.head<e.doc.length&&d0(e,t.head+1,-1);if(!i||!i.end)return t;r=!0;let a=i.start.from==t.head?i.end.to:i.end.from;return n?O.range(t.anchor,a):O.cursor(a)});return r?(t(ny(e,i)),!0):!1}var r2=({state:e,dispatch:t})=>n2(e,t,!1);function i2(e,t,n){let r=ty(e.state.selection,e=>{e.undirectional&&e.head>=e.anchor!=t&&(e=O.range(e.head,e.anchor));let r=n(e);return O.range(e.anchor,r.head,r.goalColumn,r.bidiLevel||void 0,r.assoc)});return!r.eq(e.state.selection)&&(e.dispatch(ny(e.state,r)),!0)}function a2(e,t){return i2(e,t,n=>e.moveByChar(n,t))}var o2=e=>a2(e,!Q(e)),s2=e=>a2(e,Q(e));function c2(e,t){return i2(e,t,n=>e.moveByGroup(n,t))}var l2=e=>c2(e,!Q(e)),u2=e=>c2(e,Q(e)),d2=e=>{let t=!Q(e);return i2(e,t,n=>fy(e.state,n,t))},f2=e=>{let t=Q(e);return i2(e,t,n=>fy(e.state,n,t))};function p2(e,t){return i2(e,t,n=>e.moveVertically(n,t))}var m2=e=>p2(e,!1),h2=e=>p2(e,!0);function g2(e,t){return i2(e,t,n=>e.moveVertically(n,t,vy(e).height))}var _2=e=>g2(e,!1),v2=e=>g2(e,!0),y2=e=>i2(e,!0,t=>Sy(e,t,!0)),b2=e=>i2(e,!1,t=>Sy(e,t,!1)),x2=e=>{let t=!Q(e);return i2(e,t,n=>Sy(e,n,t))},S2=e=>{let t=Q(e);return i2(e,t,n=>Sy(e,n,t))},C2=e=>i2(e,!1,t=>O.cursor(e.lineBlockAt(t.head).from)),w2=e=>i2(e,!0,t=>O.cursor(e.lineBlockAt(t.head).to)),T2=({state:e,dispatch:t})=>(t(ny(e,{anchor:0})),!0),E2=({state:e,dispatch:t})=>(t(ny(e,{anchor:e.doc.length})),!0),e4=({state:e,dispatch:t})=>(t(ny(e,{anchor:e.selection.main.anchor,head:0})),!0),t4=({state:e,dispatch:t})=>(t(ny(e,{anchor:e.selection.main.anchor,head:e.doc.length})),!0),n4=({state:e,dispatch:t})=>(t(e.update({selection:{anchor:0,head:e.doc.length},userEvent:`select`})),!0),r4=({state:e,dispatch:t})=>{let n=S4(e).map(({from:t,to:n})=>O.undirectionalRange(t,Math.min(n+1,e.doc.length)));return t(e.update({selection:O.create(n),userEvent:`select`})),!0},i4=({state:e,dispatch:t})=>{let n=ty(e.selection,t=>{let n=w_(e),r=n.resolveStack(t.from,1);if(t.empty){let e=n.resolveStack(t.from,-1);e.node.from>=r.node.from&&e.node.to<=r.node.to&&(r=e)}for(let e=r;e;e=e.next){let{node:n}=e;if((n.from<t.from&&n.to>=t.to||n.to>t.to&&n.from<=t.from)&&e.next)return O.undirectionalRange(n.from,n.to)}return t});return!n.eq(e.selection)&&(t(ny(e,n)),!0)};function a4(e,t){let{state:n}=e,r=n.selection,i=n.selection.ranges.slice();for(let r of n.selection.ranges){let a=n.doc.lineAt(r.head);if(t?a.to<e.state.doc.length:a.from>0)for(let n=r;;){let r=e.moveVertically(n,t);if(r.head<a.from||r.head>a.to){i.some(e=>e.head==r.head)||i.push(r);break}if(r.head==n.head)break;n=r}}return i.length!=r.ranges.length&&(e.dispatch(ny(n,O.create(i,i.length-1))),!0)}var o4=e=>a4(e,!1),s4=e=>a4(e,!0),c4=({state:e,dispatch:t})=>{let n=e.selection,r=null;return n.ranges.length>1?r=O.create([n.main]):n.main.empty||(r=O.create([O.cursor(n.main.head)])),r?(t(ny(e,r)),!0):!1};function l4(e,t){if(e.state.readOnly)return!1;let n=`delete.selection`,{state:r}=e,i=r.changeByRange(r=>{let{from:i,to:a}=r;if(i==a){let o=t(r);o<i?(n=`delete.backward`,o=u4(e,o,!1)):o>i&&(n=`delete.forward`,o=u4(e,o,!0)),i=Math.min(i,o),a=Math.max(a,o)}else i=u4(e,i,!1),a=u4(e,a,!0);return i==a?{range:r}:{changes:{from:i,to:a},range:O.cursor(i,i<r.head?-1:1)}});return!i.changes.empty&&(e.dispatch(r.update(i,{scrollIntoView:!0,userEvent:n,effects:n==`delete.selection`?G.announce.of(r.phrase(`Selection deleted`)):void 0})),!0)}function u4(e,t,n){if(e instanceof G)for(let r of e.state.facet(G.atomicRanges).map(t=>t(e)))r.between(t,t,(e,r)=>{e<t&&r>t&&(t=n?r:e)});return t}var d4=(e,t,n)=>l4(e,r=>{let i=r.from,{state:a}=e,o=a.doc.lineAt(i),s,c;if(n&&!t&&i>o.from&&i<o.from+200&&!/[^ \t]/.test(s=o.text.slice(0,i-o.from))){if(s[s.length-1]==`	`)return i-1;let e=rr(s,a.tabSize)%u1(a)||u1(a);for(let t=0;t<e&&s[s.length-1-t]==` `;t++)i--;c=i}else(c=E(o.text,i-o.from,t,t)+o.from)==i&&o.number!=(t?a.doc.lines:1)?c+=t?1:-1:!t&&/[\ufe00-\ufe0f]/.test(o.text.slice(c-o.from,i-o.from))&&(c=E(o.text,c-o.from,!1,!1)+o.from);return c}),f4=e=>d4(e,!1,!0),p4=e=>d4(e,!0,!1),m4=(e,t)=>l4(e,n=>{let r=n.head,{state:i}=e,a=i.doc.lineAt(r),o=i.charCategorizer(r);for(let e=null;;){if(r==(t?a.to:a.from)){r==n.head&&a.number!=(t?i.doc.lines:1)&&(r+=t?1:-1);break}let s=E(a.text,r-a.from,t)+a.from,c=a.text.slice(Math.min(r,s)-a.from,Math.max(r,s)-a.from),l=o(c);if(e!=null&&l!=e)break;(c!=` `||r!=n.head)&&(e=l),r=s}return r}),h4=e=>m4(e,!1),g4=e=>m4(e,!0),_4=e=>l4(e,t=>{let n=e.lineBlockAt(t.head).to;return t.head<n?n:Math.min(e.state.doc.length,t.head+1)}),v4=e=>l4(e,t=>{let n=e.moveToLineBoundary(t,!1).head;return t.head>n?n:Math.max(0,t.head-1)}),y4=e=>l4(e,t=>{let n=e.moveToLineBoundary(t,!0).head;return t.head<n?n:Math.min(e.state.doc.length,t.head+1)}),b4=({state:e,dispatch:t})=>{if(e.readOnly)return!1;let n=e.changeByRange(e=>({changes:{from:e.from,to:e.to,insert:w.of([``,``])},range:O.cursor(e.from)}));return t(e.update(n,{scrollIntoView:!0,userEvent:`input`})),!0},x4=({state:e,dispatch:t})=>{if(e.readOnly)return!1;let n=e.changeByRange(t=>{if(!t.empty||t.from==0||t.from==e.doc.length)return{range:t};let n=t.from,r=e.doc.lineAt(n),i=n==r.from?n-1:E(r.text,n-r.from,!1)+r.from,a=n==r.to?n+1:E(r.text,n-r.from,!0)+r.from;return{changes:{from:i,to:a,insert:e.doc.slice(n,a).append(e.doc.slice(i,n))},range:O.cursor(a)}});return!n.changes.empty&&(t(e.update(n,{scrollIntoView:!0,userEvent:`move.character`})),!0)};function S4(e){let t=[],n=-1;for(let r of e.selection.ranges){let i=e.doc.lineAt(r.from),a=e.doc.lineAt(r.to);if(!r.empty&&r.to==a.from&&(a=e.doc.lineAt(r.to-1)),n>=i.number){let e=t[t.length-1];e.to=a.to,e.ranges.push(r)}else t.push({from:i.from,to:a.to,ranges:[r]});n=a.number+1}return t}function C4(e,t,n){if(e.readOnly)return!1;let r=[],i=[];for(let t of S4(e)){if(n?t.to==e.doc.length:t.from==0)continue;let a=e.doc.lineAt(n?t.to+1:t.from-1),o=a.length+1;if(n){r.push({from:t.to,to:a.to},{from:t.from,insert:a.text+e.lineBreak});for(let n of t.ranges)i.push(O.range(Math.min(e.doc.length,n.anchor+o),Math.min(e.doc.length,n.head+o)))}else{r.push({from:a.from,to:t.from},{from:t.to,insert:e.lineBreak+a.text});for(let e of t.ranges)i.push(O.range(e.anchor-o,e.head-o))}}return r.length?(t(e.update({changes:r,scrollIntoView:!0,selection:O.create(i,e.selection.mainIndex),userEvent:`move.line`})),!0):!1}var w4=({state:e,dispatch:t})=>C4(e,t,!1),T4=({state:e,dispatch:t})=>C4(e,t,!0);function E4(e,t,n){if(e.readOnly)return!1;let r=[];for(let t of S4(e))n?r.push({from:t.from,insert:e.doc.slice(t.from,t.to)+e.lineBreak}):r.push({from:t.to,insert:e.lineBreak+e.doc.slice(t.from,t.to)});let i=e.changes(r);return t(e.update({changes:i,selection:e.selection.map(i,n?1:-1),scrollIntoView:!0,userEvent:`input.copyline`})),!0}var e3=({state:e,dispatch:t})=>E4(e,t,!1),t3=({state:e,dispatch:t})=>E4(e,t,!0),n3=e=>{if(e.state.readOnly)return!1;let{state:t}=e,n=t.changes(S4(t).map(({from:e,to:n})=>(e>0?e--:n<t.doc.length&&n++,{from:e,to:n}))),r=ty(t.selection,t=>{let n;if(e.lineWrapping){let r=e.lineBlockAt(t.head),i=e.coordsAtPos(t.head,t.assoc||1);i&&(n=r.bottom+e.documentTop-i.bottom+e.defaultLineHeight/2)}return e.moveVertically(t,!0,n)}).map(n);return e.dispatch({changes:n,selection:r,scrollIntoView:!0,userEvent:`delete.line`}),!0};function r3(e,t){if(/\(\)|\[\]|\{\}/.test(e.sliceDoc(t-1,t+1)))return{from:t,to:t};let n=w_(e).resolveInner(t),r=n.childBefore(t),i=n.childAfter(t),a;return r&&i&&r.to<=t&&i.from>=t&&(a=r.type.prop(K.closedBy))&&a.indexOf(i.name)>-1&&e.doc.lineAt(r.to).from==e.doc.lineAt(i.from).from&&!/\S/.test(e.sliceDoc(r.to,i.from))?{from:r.to,to:i.from}:null}var i3=o3(!1),a3=o3(!0);function o3(e){return({state:t,dispatch:n})=>{if(t.readOnly)return!1;let r=t.changeByRange(n=>{let{from:r,to:i}=n,a=t.doc.lineAt(r),o=!e&&r==i&&r3(t,r);e&&(r=i=(i<=a.to?a:t.doc.lineAt(i)).to);let s=new p1(t,{simulateBreak:r,simulateDoubleBreak:!!o}),c=f1(s,r);for(c??=rr(/^\s*/.exec(t.doc.lineAt(r).text)[0],t.tabSize);i<a.to&&/\s/.test(a.text[i-a.from]);)i++;o?{from:r,to:i}=o:r>a.from&&r<a.from+100&&!/\S/.test(a.text.slice(0,r))&&(r=a.from);let l=[``,d1(t,c)];return o&&l.push(d1(t,s.lineIndent(a.from,-1))),{changes:{from:r,to:i,insert:w.of(l)},range:O.cursor(r+1+l[1].length)}});return n(t.update(r,{scrollIntoView:!0,userEvent:`input`})),!0}}function s3(e,t){let n=-1;return e.changeByRange(r=>{let i=[];for(let a=r.from;a<=r.to;){let o=e.doc.lineAt(a);o.number>n&&(r.empty||r.to>o.from)&&(t(o,i,r),n=o.number),a=o.to+1}let a=e.changes(i);return{changes:i,range:O.range(a.mapPos(r.anchor,1),a.mapPos(r.head,1))}})}var c3=({state:e,dispatch:t})=>{if(e.readOnly)return!1;let n=Object.create(null),r=new p1(e,{overrideIndentation:e=>n[e]??-1}),i=s3(e,(t,i,a)=>{let o=f1(r,t.from);if(o==null)return;/\S/.test(t.text)||(o=0);let s=/^\s*/.exec(t.text)[0],c=d1(e,o);(s!=c||a.from<t.from+s.length)&&(n[t.from]=o,i.push({from:t.from,to:t.from+s.length,insert:c}))});return i.changes.empty||t(e.update(i,{userEvent:`indent`})),!0},l3=({state:e,dispatch:t})=>!e.readOnly&&(t(e.update(s3(e,(t,n)=>{n.push({from:t.from,insert:e.facet(l1)})}),{userEvent:`input.indent`})),!0),u3=({state:e,dispatch:t})=>!e.readOnly&&(t(e.update(s3(e,(t,n)=>{let r=/^\s*/.exec(t.text)[0];if(!r)return;let i=rr(r,e.tabSize),a=0,o=d1(e,Math.max(0,i-u1(e)));for(;a<r.length&&a<o.length&&r.charCodeAt(a)==o.charCodeAt(a);)a++;n.push({from:t.from+a,to:t.from+r.length,insert:o.slice(a)})}),{userEvent:`delete.dedent`})),!0),d3=e=>(e.setTabFocusMode(),!0),f3=[{key:`Ctrl-b`,run:oy,shift:o2,preventDefault:!0},{key:`Ctrl-f`,run:sy,shift:s2},{key:`Ctrl-p`,run:gy,shift:m2},{key:`Ctrl-n`,run:_y,shift:h2},{key:`Ctrl-a`,run:e2,shift:C2},{key:`Ctrl-e`,run:t2,shift:w2},{key:`Ctrl-d`,run:p4},{key:`Ctrl-h`,run:f4},{key:`Ctrl-k`,run:_4},{key:`Ctrl-Alt-h`,run:h4},{key:`Ctrl-o`,run:b4},{key:`Ctrl-t`,run:x4},{key:`Ctrl-v`,run:xy}],p3=[{key:`ArrowLeft`,run:oy,shift:o2,preventDefault:!0},{key:`Mod-ArrowLeft`,mac:`Alt-ArrowLeft`,run:ly,shift:l2,preventDefault:!0},{mac:`Cmd-ArrowLeft`,run:Ty,shift:x2,preventDefault:!0},{key:`ArrowRight`,run:sy,shift:s2,preventDefault:!0},{key:`Mod-ArrowRight`,mac:`Alt-ArrowRight`,run:uy,shift:u2,preventDefault:!0},{mac:`Cmd-ArrowRight`,run:Ey,shift:S2,preventDefault:!0},{key:`ArrowUp`,run:gy,shift:m2,preventDefault:!0},{mac:`Cmd-ArrowUp`,run:T2,shift:e4},{mac:`Ctrl-ArrowUp`,run:by,shift:_2},{key:`ArrowDown`,run:_y,shift:h2,preventDefault:!0},{mac:`Cmd-ArrowDown`,run:E2,shift:t4},{mac:`Ctrl-ArrowDown`,run:xy,shift:v2},{key:`PageUp`,run:by,shift:_2},{key:`PageDown`,run:xy,shift:v2},{key:`Home`,run:wy,shift:b2,preventDefault:!0},{key:`Mod-Home`,run:T2,shift:e4},{key:`End`,run:Cy,shift:y2,preventDefault:!0},{key:`Mod-End`,run:E2,shift:t4},{key:`Enter`,run:i3,shift:i3},{key:`Mod-a`,run:n4},{key:`Backspace`,run:f4,shift:f4,preventDefault:!0},{key:`Delete`,run:p4,preventDefault:!0},{key:`Mod-Backspace`,mac:`Alt-Backspace`,run:h4,preventDefault:!0},{key:`Mod-Delete`,mac:`Alt-Delete`,run:g4,preventDefault:!0},{mac:`Mod-Backspace`,run:v4,preventDefault:!0},{mac:`Mod-Delete`,run:y4,preventDefault:!0}].concat(f3.map(e=>({mac:e.key,run:e.run,shift:e.shift}))),m3=[{key:`Alt-ArrowLeft`,mac:`Ctrl-ArrowLeft`,run:py,shift:d2},{key:`Alt-ArrowRight`,mac:`Ctrl-ArrowRight`,run:my,shift:f2},{key:`Alt-ArrowUp`,run:w4},{key:`Shift-Alt-ArrowUp`,run:e3},{key:`Alt-ArrowDown`,run:T4},{key:`Shift-Alt-ArrowDown`,run:t3},{key:`Mod-Alt-ArrowUp`,run:o4},{key:`Mod-Alt-ArrowDown`,run:s4},{key:`Escape`,run:c4},{key:`Mod-Enter`,run:a3},{key:`Alt-l`,mac:`Ctrl-l`,run:r4},{key:`Mod-i`,run:i4,preventDefault:!0},{key:`Mod-[`,run:u3},{key:`Mod-]`,run:l3},{key:`Mod-Alt-\\`,run:c3},{key:`Shift-Mod-k`,run:n3},{key:`Shift-Mod-\\`,run:r2},{key:`Mod-/`,run:x0},{key:`Alt-A`,mac:`Ctrl-A`,run:w0},{key:`Ctrl-m`,mac:`Shift-Alt-m`,run:d3}].concat(p3),h3=class e{constructor(e,t,n,r,i,a,o,s,c,l=0,u){this.p=e,this.stack=t,this.state=n,this.reducePos=r,this.pos=i,this.score=a,this.buffer=o,this.bufferBase=s,this.curContext=c,this.lookAhead=l,this.parent=u}toString(){return`[${this.stack.filter((e,t)=>t%3==0).concat(this.state)}]@${this.pos}${this.score?`!`+this.score:``}`}static start(t,n,r=0){let i=t.parser.context;return new e(t,[],n,r,r,0,[],0,i?new g3(i,i.start):null,0,null)}get context(){return this.curContext?this.curContext.context:null}pushState(e,t){this.stack.push(this.state,t,this.bufferBase+this.buffer.length),this.state=e}reduce(e){let t=e>>19,n=e&65535,{parser:r}=this.p,i=this.reducePos<this.pos-25&&this.setLookAhead(this.pos),a=r.dynamicPrecedence(n);if(a&&(this.score+=a),t==0){n<r.minRepeatTerm&&this.reducePos<this.pos&&(this.reducePos=this.pos),this.reduceContext(n,this.reducePos),this.pushState(r.getGoto(this.state,n,!0),this.reducePos),n<r.minRepeatTerm&&this.storeNode(n,this.reducePos,this.reducePos,i?8:4,!0);return}let o=this.stack.length-(t-1)*3-(e&262144?6:0),s=o?this.stack[o-2]:this.p.ranges[0].from;n<r.minRepeatTerm&&s==this.reducePos&&this.reducePos<this.pos&&(this.reducePos=this.pos);let c=this.reducePos-s;c>=2e3&&!this.p.parser.nodeSet.types[n]?.isAnonymous&&(s==this.p.lastBigReductionStart?(this.p.bigReductionCount++,this.p.lastBigReductionSize=c):this.p.lastBigReductionSize<c&&(this.p.bigReductionCount=1,this.p.lastBigReductionStart=s,this.p.lastBigReductionSize=c));let l=o?this.stack[o-1]:0,u=this.bufferBase+this.buffer.length-l;if(n<r.minRepeatTerm||e&131072){let e=r.stateFlag(this.state,1)?this.pos:this.reducePos;this.storeNode(n,s,e,u+4,!0)}if(e&262144)this.state=this.stack[o];else{let e=this.stack[o-3];this.state=r.getGoto(e,n,!0)}for(;this.stack.length>o;)this.stack.pop();this.reduceContext(n,s)}storeNode(e,t,n,r=4,i=!1){if(e==0&&(!this.stack.length||this.stack[this.stack.length-1]<this.buffer.length+this.bufferBase)){let e=this.buffer.length;if(e>0&&this.buffer[e-4]==0&&this.buffer[e-1]>-1){if(t==n)return;if(this.buffer[e-2]>=t){this.buffer[e-2]=n;return}}}if(!i||this.pos==n)this.buffer.push(e,t,n,r);else{let i=this.buffer.length;if(i>0&&(this.buffer[i-4]!=0||this.buffer[i-1]<0)){let e=!1;for(let t=i;t>0&&this.buffer[t-2]>n;t-=4)if(this.buffer[t-1]>=0){e=!0;break}if(e)for(;i>0&&this.buffer[i-2]>n;)this.buffer[i]=this.buffer[i-4],this.buffer[i+1]=this.buffer[i-3],this.buffer[i+2]=this.buffer[i-2],this.buffer[i+3]=this.buffer[i-1],i-=4,r>4&&(r-=4)}this.buffer[i]=e,this.buffer[i+1]=t,this.buffer[i+2]=n,this.buffer[i+3]=r}}shift(e,t,n,r){if(e&131072)this.pushState(e&65535,this.pos);else if(e&262144)this.pos=r,this.shiftContext(t,n),t<=this.p.parser.maxNode&&this.buffer.push(t,n,r,4);else{let i=e,{parser:a}=this.p;this.pos=r;let o=a.stateFlag(i,1);!o&&(r>n||t<=a.maxNode)&&(this.reducePos=r),this.shiftContext(t,n),this.pushState(i,o?n:Math.min(n,this.reducePos)),t<=a.maxNode&&this.buffer.push(t,n,r,4)}}apply(e,t,n,r){e&65536?this.reduce(e):this.shift(e,t,n,r)}useNode(e,t,n){let r=this.p.reused.length-1;(r<0||this.p.reused[r]!=e)&&(this.p.reused.push(e),r++);let i=this.reducePos=this.pos=n+e.length;this.pushState(t,n),this.buffer.push(r,n,i,-1),this.curContext&&this.updateContext(this.curContext.tracker.reuse(this.curContext.context,e,this,this.p.stream,this.pos-e.length))}split(){let t=this,n=t.buffer.length;for(n&&t.buffer[n-4]==0&&(n-=4);n>0&&t.buffer[n-2]>t.reducePos;)n-=4;let r=t.buffer.slice(n),i=t.bufferBase+n;for(;t&&i==t.bufferBase;)t=t.parent;return new e(this.p,this.stack.slice(),this.state,this.reducePos,this.pos,this.score,r,i,this.curContext,this.lookAhead,t)}recoverByDelete(e,t){let n=e<=this.p.parser.maxNode;n&&this.storeNode(e,this.pos,t,4),this.storeNode(0,this.pos,t,n?8:4),this.pos=this.reducePos=t,this.score-=190}canShift(e){for(let t=new _3(this);;){let n=this.p.parser.stateSlot(t.state,4)||this.p.parser.hasAction(t.state,e);if(n==0)return!1;if(!(n&65536))return!0;t.reduce(n)}}recoverByInsert(e){if(this.stack.length>=300)return[];let t=this.p.parser.nextStates(this.state);if(t.length>8||this.stack.length>=120){let n=[];for(let r=0,i;r<t.length;r+=2)(i=t[r+1])!=this.state&&this.p.parser.hasAction(i,e)&&n.push(t[r],i);if(this.stack.length<120)for(let e=0;n.length<8&&e<t.length;e+=2){let r=t[e+1];n.some((e,t)=>t&1&&e==r)||n.push(t[e],r)}t=n}let n=[];for(let e=0;e<t.length&&n.length<4;e+=2){let r=t[e+1];if(r==this.state)continue;let i=this.split();i.pushState(r,this.pos),i.storeNode(0,i.pos,i.pos,4,!0),i.shiftContext(t[e],this.pos),i.reducePos=this.pos,i.score-=200,n.push(i)}return n}forceReduce(){let{parser:e}=this.p,t=e.stateSlot(this.state,5);if(!(t&65536))return!1;if(!e.validAction(this.state,t)){let n=t>>19,r=t&65535,i=this.stack.length-n*3;if(i<0||e.getGoto(this.stack[i],r,!1)<0){let e=this.findForcedReduction();if(e==null)return!1;t=e}this.storeNode(0,this.pos,this.pos,4,!0),this.score-=100}return this.reducePos=this.pos,this.reduce(t),!0}findForcedReduction(){let{parser:e}=this.p,t=[],n=(r,i)=>{if(!t.includes(r))return t.push(r),e.allActions(r,t=>{if(!(t&393216)){if(t&65536){let n=(t>>19)-i;if(n>1){let r=t&65535,i=this.stack.length-n*3;if(i>=0&&e.getGoto(this.stack[i],r,!1)>=0)return n<<19|65536|r}}else{let e=n(t,i+1);if(e!=null)return e}}})};return n(this.state,0)}forceAll(){for(;!this.p.parser.stateFlag(this.state,2);)if(!this.forceReduce()){this.storeNode(0,this.pos,this.pos,4,!0);break}return this}get deadEnd(){if(this.stack.length!=3)return!1;let{parser:e}=this.p;return e.data[e.stateSlot(this.state,1)]==65535&&!e.stateSlot(this.state,4)}restart(){this.storeNode(0,this.pos,this.pos,4,!0),this.state=this.stack[0],this.stack.length=0}sameState(e){if(this.state!=e.state||this.stack.length!=e.stack.length)return!1;for(let t=0;t<this.stack.length;t+=3)if(this.stack[t]!=e.stack[t])return!1;return!0}get parser(){return this.p.parser}dialectEnabled(e){return this.p.parser.dialect.flags[e]}shiftContext(e,t){this.curContext&&this.updateContext(this.curContext.tracker.shift(this.curContext.context,e,this,this.p.stream,t))}reduceContext(e,t){this.curContext&&this.updateContext(this.curContext.tracker.reduce(this.curContext.context,e,this,this.p.stream,t))}emitContext(){let e=this.buffer.length-1;(e<0||this.buffer[e]!=-3)&&this.storeNode(this.curContext.hash,this.reducePos,this.reducePos,-3,!0)}emitLookAhead(){let e=this.buffer.length-1;(e<0||this.buffer[e]!=-4)&&this.buffer.push(this.lookAhead,this.pos,this.pos,-4)}updateContext(e){if(e!=this.curContext.context){let t=new g3(this.curContext.tracker,e);t.hash!=this.curContext.hash&&this.emitContext(),this.curContext=t}}setLookAhead(e){return e<=this.lookAhead?!1:(this.emitLookAhead(),this.lookAhead=e,!0)}close(){this.curContext&&this.curContext.tracker.strict&&this.emitContext(),this.lookAhead>0&&this.emitLookAhead()}},g3=class{constructor(e,t){this.tracker=e,this.context=t,this.hash=e.strict?e.hash(t):0}},_3=class{constructor(e){this.start=e,this.state=e.state,this.stack=e.stack,this.base=this.stack.length}reduce(e){let t=e&65535,n=e>>19;n==0?(this.stack==this.start.stack&&(this.stack=this.stack.slice()),this.stack.push(this.state,0,0),this.base+=3):this.base-=(n-1)*3;let r=this.start.p.parser.getGoto(this.stack[this.base-3],t,!0);this.state=r}},v3=class e{constructor(e,t,n){this.stack=e,this.pos=t,this.index=n,this.buffer=e.buffer,this.index==0&&this.maybeNext()}static create(t,n=t.bufferBase+t.buffer.length){return new e(t,n,n-t.bufferBase)}maybeNext(){let e=this.stack.parent;e!=null&&(this.index=this.stack.bufferBase-e.bufferBase,this.stack=e,this.buffer=e.buffer)}get id(){return this.buffer[this.index-4]}get start(){return this.buffer[this.index-3]}get end(){return this.buffer[this.index-2]}get size(){return this.buffer[this.index-1]}next(){this.index-=4,this.pos-=4,this.index==0&&this.maybeNext()}fork(){return new e(this.stack,this.pos,this.index)}};function y3(e,t=Uint16Array){if(typeof e!=`string`)return e;let n=null;for(let r=0,i=0;r<e.length;){let a=0;for(;;){let t=e.charCodeAt(r++),n=!1;if(t==126){a=65535;break}t>=92&&t--,t>=34&&t--;let i=t-32;if(i>=46&&(i-=46,n=!0),a+=i,n)break;a*=46}n?n[i++]=a:n=new t(a)}return n}var b3=class{constructor(){this.start=-1,this.value=-1,this.end=-1,this.extended=-1,this.lookAhead=0,this.mask=0,this.context=0}},x3=new b3,S3=class{constructor(e,t){this.input=e,this.ranges=t,this.chunk=``,this.chunkOff=0,this.chunk2=``,this.chunk2Pos=0,this.next=-1,this.token=x3,this.rangeIndex=0,this.pos=this.chunkPos=t[0].from,this.range=t[0],this.end=t[t.length-1].to,this.readNext()}resolveOffset(e,t){let n=this.range,r=this.rangeIndex,i=this.pos+e;for(;i<n.from;){if(!r)return null;let e=this.ranges[--r];i-=n.from-e.to,n=e}for(;t<0?i>n.to:i>=n.to;){if(r==this.ranges.length-1)return null;let e=this.ranges[++r];i+=e.from-n.to,n=e}return i}clipPos(e){if(e>=this.range.from&&e<this.range.to)return e;for(let t of this.ranges)if(t.to>e)return Math.max(e,t.from);return this.end}peek(e){let t=this.chunkOff+e,n,r;if(t>=0&&t<this.chunk.length)n=this.pos+e,r=this.chunk.charCodeAt(t);else{let t=this.resolveOffset(e,1);if(t==null)return-1;if((n=t)>=this.chunk2Pos&&n<this.chunk2Pos+this.chunk2.length)r=this.chunk2.charCodeAt(n-this.chunk2Pos);else{let e=this.rangeIndex,t=this.range;for(;t.to<=n;)t=this.ranges[++e];this.chunk2=this.input.chunk(this.chunk2Pos=n),n+this.chunk2.length>t.to&&(this.chunk2=this.chunk2.slice(0,t.to-n)),r=this.chunk2.charCodeAt(0)}}return n>=this.token.lookAhead&&(this.token.lookAhead=n+1),r}acceptToken(e,t=0){let n=t?this.resolveOffset(t,-1):this.pos;if(n==null||n<this.token.start)throw RangeError(`Token end out of bounds`);this.token.value=e,this.token.end=n}acceptTokenTo(e,t){this.token.value=e,this.token.end=t}getChunk(){if(this.pos>=this.chunk2Pos&&this.pos<this.chunk2Pos+this.chunk2.length){let{chunk:e,chunkPos:t}=this;this.chunk=this.chunk2,this.chunkPos=this.chunk2Pos,this.chunk2=e,this.chunk2Pos=t,this.chunkOff=this.pos-this.chunkPos}else{this.chunk2=this.chunk,this.chunk2Pos=this.chunkPos;let e=this.input.chunk(this.pos),t=this.pos+e.length;this.chunk=t>this.range.to?e.slice(0,this.range.to-this.pos):e,this.chunkPos=this.pos,this.chunkOff=0}}readNext(){return this.next=this.chunkOff>=this.chunk.length&&(this.getChunk(),this.chunkOff==this.chunk.length)?-1:this.chunk.charCodeAt(this.chunkOff)}advance(e=1){for(this.chunkOff+=e;this.pos+e>=this.range.to;){if(this.rangeIndex==this.ranges.length-1)return this.setDone();e-=this.range.to-this.pos,this.range=this.ranges[++this.rangeIndex],this.pos=this.range.from}return this.pos+=e,this.pos>=this.token.lookAhead&&(this.token.lookAhead=this.pos+1),this.readNext()}setDone(){return this.pos=this.chunkPos=this.end,this.range=this.ranges[this.rangeIndex=this.ranges.length-1],this.chunk=``,this.next=-1}reset(e,t){if(t?(this.token=t,t.start=e,t.lookAhead=e+1,t.value=t.extended=-1):this.token=x3,this.pos!=e){if(this.pos=e,e==this.end)return this.setDone(),this;for(;e<this.range.from;)this.range=this.ranges[--this.rangeIndex];for(;e>=this.range.to;)this.range=this.ranges[++this.rangeIndex];e>=this.chunkPos&&e<this.chunkPos+this.chunk.length?this.chunkOff=e-this.chunkPos:(this.chunk=``,this.chunkOff=0),this.readNext()}return this}read(e,t){if(e>=this.chunkPos&&t<=this.chunkPos+this.chunk.length)return this.chunk.slice(e-this.chunkPos,t-this.chunkPos);if(e>=this.chunk2Pos&&t<=this.chunk2Pos+this.chunk2.length)return this.chunk2.slice(e-this.chunk2Pos,t-this.chunk2Pos);if(e>=this.range.from&&t<=this.range.to)return this.input.read(e,t);let n=``;for(let r of this.ranges){if(r.from>=t)break;r.to>e&&(n+=this.input.read(Math.max(r.from,e),Math.min(r.to,t)))}return n}},C3=class{constructor(e,t){this.data=e,this.id=t}token(e,t){let{parser:n}=t.p;T3(this.data,e,t,this.id,n.data,n.tokenPrecTable)}};C3.prototype.contextual=C3.prototype.fallback=C3.prototype.extend=!1;var w3=class{constructor(e,t,n){this.precTable=t,this.elseToken=n,this.data=typeof e==`string`?y3(e):e}token(e,t){let n=e.pos,r=0;for(;;){let n=e.next<0,i=e.resolveOffset(1,1);if(T3(this.data,e,t,0,this.data,this.precTable),e.token.value>-1)break;if(this.elseToken==null)return;if(n||r++,i==null)break;e.reset(i,e.token)}r&&(e.reset(n,e.token),e.acceptToken(this.elseToken,r))}};w3.prototype.contextual=C3.prototype.fallback=C3.prototype.extend=!1;function T3(e,t,n,r,i,a){let o=0,s=1<<r,{dialect:c}=n.p.parser;e:for(;(s&e[o])!=0;){let n=e[o+1];for(let r=o+3;r<n;r+=2)if((e[r+1]&s)>0){let n=e[r];if(c.allows(n)&&(t.token.value==-1||t.token.value==n||e6(n,t.token.value,i,a))){t.acceptToken(n);break}}let r=t.next,l=0,u=e[o+2];if(t.next<0&&u>l&&e[n+u*3-3]==65535)o=e[n+u*3-1];else{for(;l<u;){let i=l+u>>1,a=n+i+(i<<1),s=e[a],c=e[a+1]||65536;if(r<s)u=i;else if(r>=c)l=i+1;else{o=e[a+2],t.advance();continue e}}break}}}function E3(e,t,n){for(let r=t,i;(i=e[r])!=65535;r++)if(i==n)return r-t;return-1}function e6(e,t,n,r){let i=E3(n,r,t);return i<0||E3(n,r,e)<i}var $=typeof process<`u`&&/\bparse\b/.test({}.LOG),t6=null;function n6(e,t,n){let r=e.cursor(q.IncludeAnonymous);for(r.moveTo(t);;)if(!(n<0?r.childBefore(t):r.childAfter(t)))for(;;){if((n<0?r.to<t:r.from>t)&&!r.type.isError)return n<0?Math.max(0,Math.min(r.to-1,t-25)):Math.min(e.length,Math.max(r.from+1,t+25));if(n<0?r.prevSibling():r.nextSibling())break;if(!r.parent())return n<0?0:e.length}}var r6=class{constructor(e,t){this.fragments=e,this.minRepeat=t,this.i=0,this.fragment=null,this.safeFrom=-1,this.safeTo=-1,this.trees=[],this.start=[],this.index=[],this.lastRepeat=null,this.lastRepeatPos=-1,this.nextFragment()}nextFragment(){let e=this.fragment=this.i==this.fragments.length?null:this.fragments[this.i++];if(e){for(this.safeFrom=e.openStart?n6(e.tree,e.from+e.offset,1)-e.offset:e.from,this.safeTo=e.openEnd?n6(e.tree,e.to+e.offset,-1)-e.offset:e.to;this.trees.length;)this.trees.pop(),this.start.pop(),this.index.pop();this.trees.push(e.tree),this.start.push(-e.offset),this.index.push(0),this.nextStart=this.safeFrom}else this.nextStart=1e9}nodeAt(e){if(e<this.nextStart)return null;for(;this.fragment&&this.safeTo<=e;)this.nextFragment();if(!this.fragment)return null;for(;;){let t=this.trees.length-1;if(t<0)return this.nextFragment(),null;if(e<this.safeFrom)return null;let n=this.trees[t],r=this.index[t];if(r==n.children.length){this.trees.pop(),this.start.pop(),this.index.pop();continue}let i=n.children[r],a=this.start[t]+n.positions[r];if(a>e)return this.nextStart=a,null;if(i instanceof J){let n=a>this.lastRepeatPos&&i.type.id>=this.minRepeat;if(a==e||n){let t=a+i.length,r;if(a>=this.safeFrom&&t<=this.safeTo&&(!(r=i.prop(K.lookAhead))||t+r<this.fragment.to)&&(n&&(this.lastRepeat=i,this.lastRepeatPos=a),a==e))return i}this.index[t]++,a+i.length>=Math.max(this.safeFrom,e)&&(this.trees.push(i),this.start.push(a),this.index.push(0))}else this.index[t]++,this.nextStart=a+i.length}}},i6=class{constructor(e,t){this.stream=t,this.tokens=[],this.mainToken=null,this.actions=[],this.tokens=e.tokenizers.map(e=>new b3)}getActions(e){let t=0,n=null,{parser:r}=e.p,{tokenizers:i}=r,a=r.stateSlot(e.state,3),o=e.curContext?e.curContext.hash:0,s=0;for(let r=0;r<i.length;r++){if(!(1<<r&a))continue;let c=i[r],l=this.tokens[r];if((!n||c.fallback)&&((c.contextual||l.start!=e.pos||l.mask!=a||l.context!=o)&&(this.updateCachedToken(l,c,e),l.mask=a,l.context=o),l.lookAhead>l.end+25&&(s=Math.max(l.lookAhead,s)),l.value!=0)){let r=t;if(l.extended>-1&&(t=this.addActions(e,l.extended,l.end,t)),t=this.addActions(e,l.value,l.end,t),!c.extend&&(n=l,t>r))break}}for(;this.actions.length>t;)this.actions.pop();return s&&e.setLookAhead(s),!n&&e.pos==this.stream.end&&(n=new b3,n.value=e.p.parser.eofTerm,n.start=n.end=e.pos,t=this.addActions(e,n.value,n.end,t)),this.mainToken=n,this.actions}getMainToken(e){if(this.mainToken)return this.mainToken;let t=new b3,{pos:n,p:r}=e;return t.start=n,t.end=Math.min(n+1,r.stream.end),t.value=n==r.stream.end?r.parser.eofTerm:0,t}updateCachedToken(e,t,n){let r=this.stream.clipPos(n.pos);if(t.token(this.stream.reset(r,e),n),e.value>-1){let{parser:t}=n.p;for(let r=0;r<t.specialized.length;r++)if(t.specialized[r]==e.value){let i=t.specializers[r](this.stream.read(e.start,e.end),n);if(i>=0&&n.p.parser.dialect.allows(i>>1)){i&1?e.extended=i>>1:e.value=i>>1;break}}}else e.value=0,e.end=this.stream.clipPos(r+1)}putAction(e,t,n,r){for(let t=0;t<r;t+=3)if(this.actions[t]==e)return r;return this.actions[r++]=e,this.actions[r++]=t,this.actions[r++]=n,r}addActions(e,t,n,r){let{state:i}=e,{parser:a}=e.p,{data:o}=a;for(let e=0;e<2;e++)for(let s=a.stateSlot(i,e?2:1);;s+=3){if(o[s]==65535){if(o[s+1]==1)s=l6(o,s+2);else{r==0&&o[s+1]==2&&(r=this.putAction(l6(o,s+2),t,n,r));break}}o[s]==t&&(r=this.putAction(l6(o,s+1),t,n,r))}return r}},a6=class{constructor(e,t,n,r){this.parser=e,this.input=t,this.ranges=r,this.recovering=0,this.nextStackID=9812,this.minStackPos=0,this.reused=[],this.stoppedAt=null,this.lastBigReductionStart=-1,this.lastBigReductionSize=0,this.bigReductionCount=0,this.stream=new S3(t,r),this.tokens=new i6(e,this.stream),this.topTerm=e.top[1];let{from:i}=r[0];this.stacks=[h3.start(this,e.top[0],i)],this.fragments=n.length&&this.stream.end-i>e.bufferLength*4?new r6(n,e.minRepeatTerm):null}get parsedPos(){return this.minStackPos}advance(){let e=this.stacks,t=this.minStackPos,n=this.stacks=[],r,i;if(this.bigReductionCount>300&&e.length==1){let[t]=e;for(;t.forceReduce()&&t.stack.length&&t.stack[t.stack.length-2]>=this.lastBigReductionStart;);this.bigReductionCount=this.lastBigReductionSize=0}for(let a=0;a<e.length;a++){let o=e[a];for(;;){if(this.tokens.mainToken=null,o.pos>t)n.push(o);else if(this.advanceStack(o,n,e))continue;else{r||(r=[],i=[]),r.push(o);let e=this.tokens.getMainToken(o);i.push(e.value,e.end)}break}}if(!n.length){let e=r&&u6(r);if(e)return $&&console.log(`Finish with `+this.stackID(e)),this.stackToTree(e);if(this.parser.strict)throw $&&r&&console.log(`Stuck with token `+(this.tokens.mainToken?this.parser.getName(this.tokens.mainToken.value):`none`)),SyntaxError(`No parse at `+t);this.recovering||=5}if(this.recovering&&r){let e=this.stoppedAt!=null&&r[0].pos>this.stoppedAt?r[0]:this.runRecovery(r,i,n);if(e)return $&&console.log(`Force-finish `+this.stackID(e)),this.stackToTree(e.forceAll())}if(this.recovering){let e=this.recovering==1?1:this.recovering*3;if(n.length>e)for(n.sort((e,t)=>t.score-e.score);n.length>e;)n.pop();n.some(e=>e.reducePos>t)&&this.recovering--}else if(n.length>1){e:for(let e=0;e<n.length-1;e++){let t=n[e];for(let r=e+1;r<n.length;r++){let i=n[r];if(t.sameState(i)||t.buffer.length>500&&i.buffer.length>500){if((t.score-i.score||t.buffer.length-i.buffer.length)>0)n.splice(r--,1);else{n.splice(e--,1);continue e}}}}n.length>12&&(n.sort((e,t)=>t.score-e.score),n.splice(12,n.length-12))}this.minStackPos=n[0].pos;for(let e=1;e<n.length;e++)n[e].pos<this.minStackPos&&(this.minStackPos=n[e].pos);return null}stopAt(e){if(this.stoppedAt!=null&&this.stoppedAt<e)throw RangeError(`Can't move stoppedAt forward`);this.stoppedAt=e}tryReuse(e,t,n,r){if(!n)return null;let i=e.curContext&&e.curContext.tracker.strict,a=i?e.curContext.hash:0;for(;n;){let o=this.parser.nodeSet.types[n.type.id]==n.type?this.parser.getGoto(e.state,n.type.id):-1;if(o>-1&&n.length&&(!i||(n.prop(K.contextHash)||0)==a))return e.useNode(n,o,t),n;if(n.children.length==0||n.positions[0]>0)break;let s=n.children[0];if(s instanceof J&&(!r||s.type.id>=this.parser.minRepeatTerm))n=s;else break}return null}advanceStack(e,t,n){let r=e.pos,{parser:i}=this,a=$?this.stackID(e)+` -> `:``;if(this.stoppedAt!=null&&r>this.stoppedAt)return e.forceReduce()?e:null;if(this.fragments){let t=e.reducePos<r&&e.buffer.length&&e.buffer[e.buffer.length-2]<=e.reducePos&&this.fragments.lastRepeatPos==e.reducePos&&this.tryReuse(e,e.reducePos,this.fragments.lastRepeat,!0)||this.tryReuse(e,r,this.fragments.nodeAt(r),!1);if(t)return $&&console.log(a+this.stackID(e)+` (via reuse of ${i.getName(t.type.id)})`),!0}let o=i.stateSlot(e.state,4);if(o>0)return e.reduce(o),$&&console.log(a+this.stackID(e)+` (via always-reduce ${i.getName(o&65535)})`),!0;if(e.stack.length>=8400)for(;e.stack.length>6e3&&e.forceReduce(););let s=this.tokens.getActions(e);for(let o=0;o<s.length;){let c=s[o++],l=s[o++],u=s[o++],d=o==s.length||!n,f=d?e:e.split(),p=this.tokens.mainToken;if(f.apply(c,l,p?p.start:f.pos,u),$&&console.log(a+this.stackID(f)+` (via ${c&65536?`reduce of ${i.getName(c&65535)}`:`shift`} for ${i.getName(l)} @ ${r}${f==e?``:`, split`})`),d)return!0;f.pos>r?t.push(f):n.push(f)}return!1}advanceFully(e,t){let n=e.pos;for(;;){if(!this.advanceStack(e,null,null))return!1;if(e.pos>n)return o6(e,t),!0}}runRecovery(e,t,n){let r=null,i=!1;for(let a=0;a<e.length;a++){let o=e[a],s=t[a<<1],c=t[(a<<1)+1],l=$?this.stackID(o)+` -> `:``;if(o.deadEnd&&(i||(i=!0,o.restart(),$&&console.log(l+this.stackID(o)+` (restarted)`),this.advanceFully(o,n))))continue;let u=o.split(),d=l;for(let e=0;e<10&&u.forceReduce()&&($&&console.log(d+this.stackID(u)+` (via force-reduce)`),!this.advanceFully(u,n));e++)$&&(d=this.stackID(u)+` -> `);for(let e of o.recoverByInsert(s))$&&console.log(l+this.stackID(e)+` (via recover-insert)`),this.advanceFully(e,n);this.stream.end>o.pos?(c==o.pos&&(c++,s=0),o.recoverByDelete(s,c),$&&console.log(l+this.stackID(o)+` (via recover-delete ${this.parser.getName(s)})`),o6(o,n)):(!r||r.score<u.score)&&(r=u)}return r}stackToTree(e){return e.close(),J.build({buffer:v3.create(e),nodeSet:this.parser.nodeSet,topID:this.topTerm,maxBufferLength:this.parser.bufferLength,reused:this.reused,start:this.ranges[0].from,length:e.pos-this.ranges[0].from,minRepeatType:this.parser.minRepeatTerm})}stackID(e){let t=(t6||=new WeakMap).get(e);return t||t6.set(e,t=String.fromCodePoint(this.nextStackID++)),t+e}};function o6(e,t){for(let n=0;n<t.length;n++){let r=t[n];if(r.pos==e.pos&&r.sameState(e)){t[n].score<e.score&&(t[n]=e);return}}t.push(e)}var s6=class{constructor(e,t,n){this.source=e,this.flags=t,this.disabled=n}allows(e){return!this.disabled||this.disabled[e]==0}},c6=class e extends hg{constructor(e){if(super(),this.wrappers=[],e.version!=14)throw RangeError(`Parser version (${e.version}) doesn't match runtime version (14)`);let t=e.nodeNames.split(` `);this.minRepeatTerm=t.length;for(let n=0;n<e.repeatNodeCount;n++)t.push(``);let n=Object.keys(e.topRules).map(t=>e.topRules[t][1]),r=[];for(let e=0;e<t.length;e++)r.push([]);function i(e,t,n){r[e].push([t,t.deserialize(String(n))])}if(e.nodeProps)for(let t of e.nodeProps){let e=t[0];typeof e==`string`&&(e=K[e]);for(let n=1;n<t.length;){let r=t[n++];if(r>=0)i(r,e,t[n++]);else{let a=t[n+-r];for(let o=-r;o>0;o--)i(t[n++],e,a);n++}}}this.nodeSet=new yh(t.map((t,i)=>vh.define({name:i>=this.minRepeatTerm?void 0:t,id:i,props:r[i],top:n.indexOf(i)>-1,error:i==0,skipped:e.skippedNodes&&e.skippedNodes.indexOf(i)>-1}))),e.propSources&&(this.nodeSet=this.nodeSet.extend(...e.propSources)),this.strict=!1,this.bufferLength=ph;let a=y3(e.tokenData);this.context=e.context,this.specializerSpecs=e.specialized||[],this.specialized=new Uint16Array(this.specializerSpecs.length);for(let e=0;e<this.specializerSpecs.length;e++)this.specialized[e]=this.specializerSpecs[e].term;this.specializers=this.specializerSpecs.map(d6),this.states=y3(e.states,Uint32Array),this.data=y3(e.stateData),this.goto=y3(e.goto),this.maxTerm=e.maxTerm,this.tokenizers=e.tokenizers.map(e=>typeof e==`number`?new C3(a,e):e),this.topRules=e.topRules,this.dialects=e.dialects||{},this.dynamicPrecedences=e.dynamicPrecedences||null,this.tokenPrecTable=e.tokenPrec,this.termNames=e.termNames||null,this.maxNode=this.nodeSet.types.length-1,this.dialect=this.parseDialect(),this.top=this.topRules[Object.keys(this.topRules)[0]]}createParse(e,t,n){let r=new a6(this,e,t,n);for(let i of this.wrappers)r=i(r,e,t,n);return r}getGoto(e,t,n=!1){let r=this.goto;if(t>=r[0])return-1;for(let i=r[t+1];;){let t=r[i++],a=t&1,o=r[i++];if(a&&n)return o;for(let n=i+(t>>1);i<n;i++)if(r[i]==e)return o;if(a)return-1}}hasAction(e,t){let n=this.data;for(let r=0;r<2;r++)for(let i=this.stateSlot(e,r?2:1),a;;i+=3){if((a=n[i])==65535){if(n[i+1]==1)a=n[i=l6(n,i+2)];else if(n[i+1]==2)return l6(n,i+2);else break}if(a==t||a==0)return l6(n,i+1)}return 0}stateSlot(e,t){return this.states[e*6+t]}stateFlag(e,t){return(this.stateSlot(e,0)&t)>0}validAction(e,t){return!!this.allActions(e,e=>e==t||null)}allActions(e,t){let n=this.stateSlot(e,4),r=n?t(n):void 0;for(let n=this.stateSlot(e,1);r==null;n+=3){if(this.data[n]==65535){if(this.data[n+1]==1)n=l6(this.data,n+2);else break}r=t(l6(this.data,n+1))}return r}nextStates(e){let t=[];for(let n=this.stateSlot(e,1);;n+=3){if(this.data[n]==65535){if(this.data[n+1]==1)n=l6(this.data,n+2);else break}if(!(this.data[n+2]&1)){let e=this.data[n+1];t.some((t,n)=>n&1&&t==e)||t.push(this.data[n],e)}}return t}configure(t){let n=Object.assign(Object.create(e.prototype),this);if(t.props&&(n.nodeSet=this.nodeSet.extend(...t.props)),t.top){let e=this.topRules[t.top];if(!e)throw RangeError(`Invalid top rule name ${t.top}`);n.top=e}return t.tokenizers&&(n.tokenizers=this.tokenizers.map(e=>{let n=t.tokenizers.find(t=>t.from==e);return n?n.to:e})),t.specializers&&(n.specializers=this.specializers.slice(),n.specializerSpecs=this.specializerSpecs.map((e,r)=>{let i=t.specializers.find(t=>t.from==e.external);if(!i)return e;let a=Object.assign(Object.assign({},e),{external:i.to});return n.specializers[r]=d6(a),a})),t.contextTracker&&(n.context=t.contextTracker),t.dialect&&(n.dialect=this.parseDialect(t.dialect)),t.strict!=null&&(n.strict=t.strict),t.wrap&&(n.wrappers=n.wrappers.concat(t.wrap)),t.bufferLength!=null&&(n.bufferLength=t.bufferLength),n}hasWrappers(){return this.wrappers.length>0}getName(e){return this.termNames?this.termNames[e]:String(e<=this.maxNode&&this.nodeSet.types[e].name||e)}get eofTerm(){return this.maxNode+1}get topNode(){return this.nodeSet.types[this.top[1]]}dynamicPrecedence(e){let t=this.dynamicPrecedences;return t==null?0:t[e]||0}parseDialect(e){let t=Object.keys(this.dialects),n=t.map(()=>!1);if(e)for(let r of e.split(` `)){let e=t.indexOf(r);if(e<0)throw Error(`Undefined dialect ${r} specified`);n[e]=!0}let r=null;for(let e=0;e<t.length;e++)if(!n[e])for(let n=this.dialects[t[e]],i;(i=this.data[n++])!=65535;)(r||=new Uint8Array(this.maxTerm+1))[i]=1;return new s6(e,n,r)}static deserialize(t){return new e(t)}};function l6(e,t){return e[t]|e[t+1]<<16}function u6(e){let t=null;for(let n of e){let e=n.p.stoppedAt;(n.pos==n.p.stream.end||e!=null&&n.pos>e)&&n.p.parser.stateFlag(n.state,2)&&(!t||t.score<n.score)&&(t=n)}return t}function d6(e){if(e.external){let t=+!!e.extend;return(n,r)=>e.external(n,r)<<1|t}return e.get}var f6=Cg({null:X.null,instanceof:X.operatorKeyword,this:X.self,"new super assert open to with void":X.keyword,"class interface extends implements enum var @interface":X.definitionKeyword,"module package import":X.moduleKeyword,"switch while for if else case default do break continue return try catch finally throw yield when":X.controlKeyword,_:X.keyword,"requires exports opens uses provides public private protected static transitive abstract final strictfp synchronized native transient volatile throws value NonSealed/...":X.modifier,IntegerLiteral:X.integer,FloatingPointLiteral:X.float,"StringLiteral TextBlock":X.string,CharacterLiteral:X.character,LineComment:X.lineComment,BlockComment:X.blockComment,BooleanLiteral:X.bool,PrimitiveType:X.standard(X.typeName),TypeName:X.typeName,Identifier:X.variableName,"Annotation/Identifier MarkerAnnotation/Identifier":X.annotation,"Annotation/ScopedIdentifier/... MarkerAnnotation/ScopedIdentifier/...":X.annotation,"MethodName/Identifier":X.function(X.variableName),Definition:X.definition(X.variableName),ArithOp:X.arithmeticOperator,LogicOp:X.logicOperator,BitOp:X.bitwiseOperator,CompareOp:X.compareOperator,AssignOp:X.definitionOperator,UpdateOp:X.updateOperator,Asterisk:X.punctuation,Label:X.labelName,"( )":X.paren,"[ ]":X.squareBracket,"{ }":X.brace,".":X.derefOperator,", ;":X.separator}),p6={__proto__:null,void:34,byte:36,short:36,int:36,long:36,char:36,float:36,double:36,boolean:36,extends:50,super:52,this:64,public:70,protected:72,private:74,abstract:76,static:78,final:80,strictfp:82,default:84,synchronized:86,native:88,transient:90,volatile:92,sealed:95,value:97,non:101,instanceof:144,_:151,var:157,true:172,false:172,null:180,class:184,new:190,throws:210,implements:218,permits:225,record:229,interface:240,enum:250,switch:296,case:304,when:307,throw:312,open:325,module:327,requires:332,transitive:334,exports:336,to:338,opens:340,uses:342,provides:344,with:346,package:350,import:354,if:364,else:366,while:370,for:374,assert:386,do:392,break:396,continue:400,return:404,try:410,catch:414,finally:422,yield:433},m6=c6.deserialize({version:14,states:"#>dQ]QPOOQ%WQPOOO)QQQO'#HyO+XQQO'#CbOOQO'#Cb'#CbO+`QPO'#CaOOQO'#Co'#CoO+hQQO'#ITO-gQPO'#DOOOQO'#IT'#ITO.iQQO'#IOOOQO'#IO'#IOO1]QQO'#H}OOQO'#H}'#H}OOQO'#IX'#IXO3UQPO'#HRO4{QPO'#DOO5SQPO'#CkO7iQPO'#DhO7pQPO'#CiO8|QPO'#FlO9TQPO'#EQO:hOSO'#EXOOQO'#If'#IfO+`QPO'#FRO;_QPO'#FROOQO'#E^'#E^O<vQQO'#IaO>tQQO'#F^O?_QPO'#F]O?dQPO'#F_OOQO'#Ie'#IeO9TQPO'#FbOOQO'#Ia'#IaOOQO'#H|'#H|OOQO'#Hu'#HuOOQO'#HP'#HPOOQO'#Ht'#HtO?iQPO'#GVOOQO'#Hs'#HsOOQO'#HO'#HOQ]QPOOO?nQWO'#D_OAgQPO'#IXOAnQPO'#EjOAnQPO'#EqOAnQPO'#E|OAnQPO'#EwOAvQPO'#IjOB[QQO'#FZO9TQPO'#FmOBdQPO'#FeO+`QPO'#C`OBiQPO'#C`O+`QPO'#GQOBnQPO'#GSOBdQPO'#GXOBdQPO'#G[OAnQPO'#GaOB|QPO'#G^O9TQPO'#GdOCRQPO'#GgOF|QPO'#GiOGXQPO'#GkOGdQPO'#GmOGkQPO'#GpO9TQPO'#G{OHXQQO'#CjOHwQQO'#CjOIRQQO'#InOJnQPO'#DOOKUQPO'#EdOKvQPO'#EeOLRQPO'#InOLdQPO'#EdOLlQPO'#IuOLqQPO'#FWOOQO'#Il'#IlOOQO'#HY'#HYQ%WQPOOONjQPO'#IXOOQO'#Hy'#HyO! ]QQO,58{OOQO'#Hw'#HwOOQO'#Cj'#CjO!#bQPO,59[O!$RQPO'#IZO!$]QPO'#DbO!$kQPO'#ImO!$sQPO,5<{OOQO'#IP'#IPO!$xQQO,59_O!'yQPO,59jOOQO-E:}-E:}O+`QPO,58zO!(pQPO,58zO+`QPO,5<lO!)ZQWO'#CrOOQO,59],59]O!)bQPO'#CzO!)gQPO'#CzO!*^QQO,59dO!,VQPO,5=mOOQO-E;P-E;PO!-|QQO'#HyO!0OQQO'#CbO!2cQQO'#ITO!2sQPO'#DOO!3TQPO'#C}O!3cQPO'#IWO!3kQPO,59VO!3pQPO,59VO!4WQPO'#I_O!4cQPO,5:RO!4hQPO,5:wO!4oQPO,5<ZOBdQPO'#FeOOQO,5:S,5:SO!4zQPO,5:SO!5RQPO,59TOOQO'#Dl'#DlOOQO'#Do'#DoO9TQPO,5:TO9TQPO,5:TO9TQPO,5:TO9TQPO,5:TO9TQPO,5:TO9TQPO,5:TO9TQPO,5:TO9TQPO,5:TO9TQPO,5:TO9TQPO,5:TO9TQPO,5:iOOQO,5:l,5:lOOQO,5<W,5<WO!5YQPO,5:aO9TQPO,5<[O!5mQQO'#ITO!5uQPO'#CsOOOO'#HW'#HWO!6WOSO,5:sOOQO,5:s,5:sO!6`QPO,5;mOIRQQO,5<{O+`QPO,5;mOAnQPO,5;UOAnQPO,5;]OAnQPO,5;hOAnQPO,5;cOAnQPO,5<{O!6vQPO,5:xO9TQPO,5;vO!6}QPO,5;yO!7]QPO'#E`OOQO,5;w,5;wO!7dQPO,5;|O]QPO,5<qOOQO-E:|-E:|O!9QQPO,59yO9TQPO'#E]OGnQPO,5=ZO!9VQPO,5;UO!9hQPO,5;]O!9pQPO,5;hO!9xQPO,5;cO!:WQQO'#CpO!:]QQO,5?UO!5uQPO,5?UO!5uQPO,5?UO!:kQPO,5;uO!:|QPO,5<XO!;TQPO,5<PO!;YQQO,58zO!;bQQO,5<lO!;jQQO,5<nO+`QPO,5<nO+`QPO,5<nO]QPO,5<sO]QPO,5<vO!;rQPO'#G`O]QPO,5<xO]QPO,5<|O!<{QPO,5=OO!=VQPO,5=ROOQO'#GW'#GWOOQO,5=T,5=TO!=[QPO,5=TOOQO,5=V,5=VO!=aQPO,5=VO!=fQPO,5=XOOQO,5=X,5=XO!=mQPO'#GyO!>sQPO,5=[OGnQPO,5=dO!CTQPO,5=gO!#eQPO,59[O!C[QPO'#IZO!CcQPO,5:}O!ChQPO,5?YOIRQQO,5:}O!CsQPO,5;OOLqQPO,5;rO!C{QPO'#EfOKvQPO'#EfO!DWQPO'#IoO!D`QPO,5;POIRQQO,5?YO!5uQPO,5?YOLlQPO,5?aOOQO,5;O,5;OO!3pQPO'#CkOOQO,5?a,5?aO!HcQPO'#FXOOQO,5;r,5;rO!HjQPO,5;rO!5uQPO'#EhOOQO-E;W-E;WOOQO,5;q,5;qO+`QPO,58}O!HoQPO'#ChOOQO1G.k1G.kOOQO1G.v1G.vO!#eQPO1G.vOOQO1G0a1G0aO!HyQPO,5>uO!IbQPO,59|OAnQPO'#HZO!IiQPO,5?XOOQO1G2g1G2gO!;YQQO1G.fO+`QPO1G.fO!IqQQO1G2WO!J_QQO'#ITO!J}QWO'#CsO!KUQPO'#CtO!KdQPO'#ISO!KlQPO,59^OOQO,59f,59fO!KqQPO,59fOOQO1G/O1G/OO!KvQQO'#HyO!LXQQO'#CbOOQO,59i,59iOAnQPO,59{O!LjQPO,59{OOQO,59W,59WO!LrQQO,59WO!LwQQO,59_O!M`QQO,59iO!5YQPO'#HTO!MqQPO,5>rOOQO1G.q1G.qO!MyQQO'#C}O!N[QPO1G.qOAnQPO'#HUO!NaQPO,5>yOOQO1G/m1G/mOOQO1G0c1G0cO!5uQPO'#H[O!NiQPO1G1uO9TQPO1G1uO!;TQPO,5<POOQO1G/n1G/nO!NqQPO1G.oOOQO1G.o1G.oO#!oQPO1G/oO#$^QPO1G/oO#%{QPO1G/oO#&SQPO1G/oO#&ZQPO1G/oO#'xQPO1G/oO#(PQPO1G/oO#)nQPO1G/oO#)uQPO1G/oO#*PQPO1G/oO#*WQPO1G0TO#*_QQO'#ITO#+zQPO'#DOO!3TQPO'#DwO#,_QPO1G/{OOQO'#Ic'#IcOOQO1G/{1G/{O#.OQPO1G1vOOOO-E;U-E;UOOQO1G0_1G0_O#.fQPO'#FTOOQO1G1X1G1XO#/YQPO1G2gO!6`QPO1G1XO!9VQPO1G0pO!9hQPO1G0wO!9pQPO1G1SO!9xQPO1G0}OOQO1G0d1G0dO#/_QQO1G1aO?_QPO1G1cO+`QPO1G1cOAvQPO'#IjOOQO1G1a1G1aO#1XQQO1G1aO#1aQPO1G1bOOQO1G1e1G1eO#1hQPO1G1eO#1sQPO'#IkO#2QQPO,5:zOOQO1G2]1G2]OOQO1G/e1G/eOOQO1G2u1G2uO#2VQPO'#EaO!5uQPO'#EkO!5uQPO'#ElO!5uQPO'#EoOOQO1G0p1G0pO#2^QPO1G0pO#2cQPO1G0pO#2kQPO1G0pO#2vQPO1G0pO#3UQPO'#EsO#3lQPO1G0wO#3tQPO1G0wO#3yQPO'#FOOOQO1G1S1G1SO#4^QPO1G1SO#4cQPO'#EzO!5uQPO'#EyOOQO1G0}1G0}O#5`QPO1G0}O#5eQPO1G0}O#5mQPO1G0}O#5xQPO'#CzO#6PQPO'#CzO#8UQQO1G1fO#8]QQO1G4pO#6XQQO1G1fO!:]QQO1G4pO#:VQQO1G4pO!5uQPO1G4pO#:eQQO1G1aOOQO1G1s1G1sO#>hQPO'#FgO#ClQPO1G1kO#D[QPO'#FvOOQO1G.f1G.fOOQO1G2W1G2WO#DcQWO1G2YOOQO1G2Y1G2YO#DnQQO1G2YO#DvQQO1G2YO#H|QPO1G2_OOQO1G2b1G2bO+hQQO,5<}O#IZQPO,5<}O#IlQPO,5<zO#IsQPO,5<zOOQO1G2d1G2dOOQO1G2h1G2hOOQO1G2j1G2jO9TQPO1G2jOBdQPO1G2mOOQO1G2o1G2oOOQO1G2q1G2qOOQO1G2s1G2sO#IxQQO'#HyO#JcQQO'#CbO+hQQO'#ITO#J|QQOOO#KjQQO'#F^O#KXQQO'#IeO!3TQPO'#GzO#KqQPO,5=eOOQO'#Hm'#HmO#KyQPO1G2vO$!ZQPO'#GrOGnQPO'#GvOOQO1G2v1G2vO$!`QPO1G3OOOQO1G3R1G3RO$&pQPO,5?[OOQO1G0i1G0iOOQO1G4t1G4tO$'RQPO1G0iOOQO1G0j1G0jOOQO1G1^1G1^O!HjQPO1G1^OOQO,5;Q,5;QO!5uQPO'#EgO$'WQPO,5;QOKvQPO'#H]O$'cQPO,5?ZOOQO1G0k1G0kOLlQPO'#IpO$'kQPO1G4tOIRQQO1G4tOOQO1G4{1G4{O$'vQQO'#C}O!2sQPO'#DOOOQO,5;s,5;sO$'}QPO,5;sO$(UQPO,5;sO$(]QQO'#IaO$(dQQO'#IeO$(kQQO'#FYO$(vQPO'#FYO$)OQPO'#IqOOQO,5;S,5;SOOQO1G.i1G.iO$)^QPO'#H{O$)nQQO'#F^O$+UQPO'#FrOOQO'#H{'#H{O$+`QPO'#H{O$+}QPO'#IzO$,VQPO,59SOOQO7+$b7+$bOOQO1G4a1G4aO$,[QPO'#DfO$,fQPO'#I]OOQO'#I]'#I]OOQO1G/h1G/hOOQO,5=u,5=uOOQO-E;X-E;XOOQO7+$Q7+$QO!;YQQO7+$QOOQO7+'r7+'rO$,vQWO,58{O$,}QPO,59`OOQO,59`,59`O!5uQPO'#IVO!(uQWO'#HQO$-]QPO,5>nOOQO1G.x1G.xOOQO1G/Q1G/QOOQO1G/g1G/gOAnQPO1G/gO$-eQPO1G.rOOQO1G.r1G.rO$-jQQO1G.rOOQO1G/T1G/TO$-oQPO1G/gOOQO,5=o,5=oOOQO-E;R-E;ROOQO7+$]7+$]OOQO,5=p,5=pOOQO-E;S-E;SOOQO,5=v,5=vOOQO-E;Y-E;YO9TQPO7+'aO$-wQPO7+'aOOQO1G1k1G1kO9TQPO7+%oOOQO,5:c,5:cOOQO'#Dx'#DxO$/eQQO,5:cO$/sQPO,5:fO$0aQQO'#E{O$0lQPO'#E{OOQO'#Hc'#HcO$1WQPO,5;oOOQO,5;o,5;oOOQO7+(R7+(ROOQO7+&s7+&sOOQO7+&[7+&[O#2^QPO7+&[O#2cQPO7+&[O#2kQPO7+&[O#2vQPO7+&[O#3lQPO7+&cO#3tQPO7+&cOOQO7+&n7+&nO#4^QPO7+&nOOQO7+&i7+&iO#5`QPO7+&iO#5eQPO7+&iO#5mQPO7+&iOOQO7+&}7+&}OOQO'#F^'#F^O?_QPO7+&}O#:VQQO,5?UO!5uQPO,5?UO$1zQPO7+&{O$2YQPO7+'POOQO7+&|7+&|OOQO7+'P7+'PO9TQPO'#HXO$2hQPO,5?VOOQO1G0f1G0fO$2sQPO,5:{OOQO,5:{,5:{OOQO,5;V,5;VOOQO'#En'#EnOOQO,5;W,5;WOOQO,5;Z,5;ZO$2zQQO'#EtO!3TQPO'#EtO$3]QPO'#IrO$3eQPO,5;_O$3jQPO'#EuOOQO7+&c7+&cO$3qQPO7+&cO$3vQPO'#FPOAnQPO'#FPO$4XQPO'#ItO$4dQPO,5;jOIRQQO'#InO!5uQPO'#InO$4lQPO'#EdOOQO'#Ha'#HaO$4sQPO,5;fOOQO,5;f,5;fOOQO,5;e,5;eO$5pQPO,5;{O$5wQPO,59fO$7xQQO7+'QOOQO7+'Q7+'QOOQO7+*[7+*[O$6OQQO7+'QO$9|QQO7+'QO$:TQQO7+*[O$8PQQO7+'QO#:VQQO7+*[O$;}QPO'#HeOOQO'#He'#HeO$<VQPO,5<ROOQO,5<R,5<RO$<^QPO'#IXO$>bQPO'#FiOOQO'#Hj'#HjO$?OQPO,5<bOOQO,5<b,5<bO$?VQPO'#FwO+`QPO'#FwO+`QPO'#FwO+`QPO'#FwO$?eQPO7+'tOOQO7+'t7+'tO$?jQWO7+'tO]QPO7+'yO$?uQPO1G2iOIRQQO1G2iO$@TQPO1G2fO!7]QPO1G2fO$@[QPO1G2fO$@cQPO7+(UO$@jQPO7+(XO$@oQPO,5=fOIRQQO,5=fO$@tQPO1G3PO$A}QPO1G3POOQO1G3P1G3POOQO-E;k-E;kOOQO7+(b7+(bO!5YQPO'#GtOGnQPO,5=^OOQO,5=b,5=bO$BVQPO7+(jOOQO7+(j7+(jO$FgQPO1G4vOOQO7+&T7+&TOOQO7+&x7+&xO$FxQPO,5;ROOQO1G0l1G0lOOQO,5=w,5=wOOQO-E;Z-E;ZOOQO7+*`7+*`O$GTQPO7+*`O$G`QQO,59WOOQO1G1_1G1_O$GnQPO1G1_O$GnQPO1G1_O$GuQPO,5:xO$G|QPO,5;tO?_QPO,5;tO!5uQPO'#H^O$HRQPO,5?]O$HaQPO,5<_O$HhQPO'#IyO$HpQPO,5<^O+`QPO'#HiO$HuQPO,5?fOOQO1G.n1G.nO$H}QPO'#I^O$IVQPO,5:QOOQO<<Gl<<GlOOQO1G.z1G.zOOQO,5>q,5>qOOQO,5=l,5=lOOQO-E;O-E;OOOQO7+%R7+%ROOQO7+$^7+$^O$I[QPO7+$^OAnQPO7+%RO$IaQPO<<J{O$LOQPO<<IZOOQO1G/}1G/}O$LlQPO'#IdO$LtQPO'#DzO$LyQPO1G0QO$/hQPO'#D{O$MaQPO'#HyO$MhQPO'#CbO$MoQPO,5;gO$MtQPO,5;pO$0aQQO,5;gOOQO-E;a-E;aOOQO1G1Z1G1ZOOQO<<Iv<<IvO#2^QPO<<IvO#2cQPO<<IvO#2kQPO<<IvOOQO<<I}<<I}O$3qQPO<<I}O#3lQPO<<I}OOQO<<JY<<JYOOQO<<JT<<JTO#5`QPO<<JTO#5eQPO<<JTOOQO<<Ji<<JiO$MyQQO<<JgOOQO<<Jg<<JgO?_QPO<<JiO+`QPO<<JiOOQO<<Jk<<JkO% sQPO<<JkO%!OQPO,5=sOOQO-E;V-E;VOOQO1G0g1G0gOAnQPO,5;`O%!]QPO,5;`OOQO,5;`,5;`O%!eQQO,5;`O!5YQPO'#H_O%!vQPO,5?^OOQO1G0y1G0yOKUQPO'#EdO%#OQPO'#EvOOQO'#Is'#IsOOQO'#H`'#H`O%#WQPO,5;aOOQO,5;a,5;aOOQO,5;k,5;kO%#_QPO,5;kO%#mQPO,5;kO%$OQPO'#HbO%$fQPO,5?`O%$qQPO'#FQOOQO1G1U1G1UO%$xQPO1G1UOIRQQO,5;gOOQO-E;_-E;_OOQO1G1Q1G1QOOQO1G1g1G1gO%$}QPO1G1gOOQO<<Jl<<JlO%'OQQO<<JlOOQO<<Mv<<MvO%%UQQO<<JlO%'VQQO<<MvO%)PQPO,5<SOOQO,5>P,5>POOQO-E;c-E;cOOQO1G1m1G1mO%)ZQQO'#ITO%*vQPO'#IxO%+TQPO'#F_O%+]QPO'#IwO%+kQPO'#IXO%-UQPO,5<TOOQO,5<T,5<TOOQO-E;h-E;hOOQO1G1|1G1|O%-aQQO,5<cOOQO'#Hk'#HkO$?VQPO,5<cOOQO'#I{'#I{O%-iQQO,5<cO%-zQQO,5<cOOQO<<K`<<K`O%.SQPO<<K`OOQO<<Ke<<KeO9TQPO7+(TO%.XQPO7+(TO!7]QPO7+(QO%.gQPO7+(QO%.lQPO7+(QOOQO<<Kp<<KpOOQO<<Ks<<KsO9TQPO1G3QO%.sQPO1G3QOOQO,5>Z,5>ZOOQO7+(k7+(kO%.xQPO7+(kOOQO-E;m-E;mO%0RQWO'#GuO%0aQWO'#IOO%0yQWO'#H}OAnQPO,5=`O!3TQPO,5=`OOQO1G2x1G2xOOQO<<LU<<LUOOQO7+*b7+*bO%1QQPO1G0mOOQO<<Mz<<MzOOQO7+&y7+&yO%1]QPO7+&yO%1dQPO1G1cO%1oQQO1G1`OOQO1G1`1G1`O%1zQPO1G1`OOQO,5=x,5=xOOQO-E;[-E;[OOQO1G1y1G1yO%2PQPO'#HhO%2^QPO,5?eOOQO1G1x1G1xO%2fQPO'#FsOOQO,5>T,5>TOOQO-E;g-E;gO%2kQPO'#HSO%2xQPO,5>xOOQO1G/l1G/lOOQO<<Gx<<GxOOQO<<Hm<<HmO%3QQPO'#HVO%3kQPO,5?OOOQO7+%l7+%lOOQO,5:g,5:gOOQO1G1R1G1RO%3sQPO1G1[O%3xQPO1G1RO%3}QPO1G1[OOQOAN?bAN?bO#2^QPOAN?bO#2cQPOAN?bOOQOAN?iAN?iO$3qQPOAN?iOOQOAN?oAN?oO#5`QPOAN?oOOQOAN@TAN@TO?_QPOAN@TOOQOAN@VAN@VOOQO1G0z1G0zOAnQPO1G0zO%4SQPO1G0zOOQO,5=y,5=yOOQO-E;]-E;]O%#OQPO,5;bOOQO,5;b,5;bOOQO-E;^-E;^OOQO1G0{1G0{OOQO1G1V1G1VO%4[QPO1G1VOOQO,5=|,5=|OOQO-E;`-E;`O%4jQPO,5;lOOQO7+&p7+&pOOQO7+'R7+'ROOQOAN@WAN@WOOQOANCbANCbOOQO1G1n1G1nO%6UQPO'#HgO%6]QPO,5?dO!5YQPO'#HfO%6hQPO,5?cO%4qQPO1G1oOOQO1G1}1G1}O%6vQQO1G1}OOQO-E;i-E;iO%7OQQO'#I|O%6yQPO1G1}O%-oQPO1G1}O+`QPO1G1}OOQOAN@zAN@zO%7ZQPO<<KoO9TQPO<<KoO%7bQPO<<KlOOQO<<Kl<<KlO!7]QPO<<KlO%7gQPO7+(lO9TQPO7+(lOOQO<<LV<<LVP!=mQPO'#HoO!5uQPO'#HnO%7qQWO,5=aO%8_QWO,59dO%8fQPO1G2zOAnQPO1G2zOOQO<<Je<<JeO?_QPO7+&zO%8kQPO7+&zOOQO7+&z7+&zOOQO,5>S,5>SOOQO-E;f-E;fOOQO,5=n,5=nOOQO-E;Q-E;QOOQO,5=q,5=qOOQO-E;T-E;TO%8pQPO7+&vOOQO7+&m7+&mO%9OQPO7+&vOOQOG24|G24|O#2^QPOG24|OOQOG25TG25TOOQOG25ZG25ZOOQOG25oG25oOOQO7+&f7+&fOAnQPO7+&fOOQO1G0|1G0|OOQO7+&q7+&qO%9TQPO,5>ROOQO,5>R,5>ROOQO-E;e-E;eOOQO,5>Q,5>QOOQO-E;d-E;dO%)oQPO'#EQO%9bQPO7+'ZOOQO7+'i7+'iO+`QPO'#HlO%:oQPO,5?hO%:wQPO7+'iO%:|QQO'#I}OOQOANAZANAZO%;XQPOANAZOOQOANAWANAWO%;`QPOANAWO%;eQPO<<LWO%;oQWO,5>YO!5uQPO,5>YOOQO-E;l-E;lOOQO7+(f7+(fO%;}QPO7+(fO%<SQPO<<JfOOQO<<Jf<<JfOOQO'#Hd'#HdO%<XQPO<<JbOOQO<<Jb<<JbO$HaQPO<<JbO%<XQPO<<JbOOQOLD*hLD*hOOQO<<JQ<<JQO%<gQQO,5>WOOQO-E;j-E;jOOQO<<KT<<KTO%<rQPO,5?iOOQOG26uG26uOOQOG26rG26rO%<zQWO1G3tOOQO<<LQ<<LQOOQOAN@QAN@QOOQO-E;b-E;bOOQOAN?|AN?|O$HaQPOAN?|O%=YQPOAN?|O%=_QPOAN?|O%=mQPOG25hOOQOG25hG25hO$HaQPOG25hOOQOLD+SLD+SO%=rQPOLD+SOOQO!$'Nn!$'NnO+`QPO'#CaO%=wQQO'#H}O%>RQQO,59dO%>]QQO'#HyO%>pQQO'#HyO%@pQQO'#HyO%AQQQO'#CbO%AeQQO'#CbO%CeQQO'#CbO%CuQPO,59TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5:TO%4qQPO,5<[O%4qQPO1G1uO%C|QPO1G.oO%EhQPO1G/oO%F|QPO1G/oO%HbQPO1G/oO%HiQPO1G/oO%HpQPO1G/oO%JUQPO1G/oO%J]QPO1G/oO%KqQPO1G/oO%KxQPO1G/oO%LPQPO1G1vO%MbQPO1G1kO%MrQPO1G1kO%4qQPO7+'aO%4qQPO7+%oO%N[QPO<<IZO& _QPO'#CiO%4qQPO'#EQO%4qQPO'#FbO& dQPO,5<ZO!;TQPO,5<PO!;TQPO,5<PO& oQPO1G1uO& wQPO1G0TO5SQPO'#CkOBdQPO'#FeOBdQPO'#FeO9TQPO,5:iOCRQPO,5<qO&!OQPO,5<qOCRQPO,5<sO&!OQPO,5<sOCRQPO,5<vO&!OQPO,5<vOCRQPO,5<xO&!OQPO,5<xOCRQPO,5<|O&!OQPO,5<|OCRQPO7+'yO&!OQPO7+'yO&%yQPO'#GVO&&OQPO'#GVOBdQPO'#GXOBdQPO'#GXOBdQPO'#G[OBdQPO'#G[OB|QPO'#G^OB|QPO'#G^O&&TQPO1G2_O&&]QPO1G2_",stateData:"&&q~OPOSQOS&fOS~OZaOaZObZOj!ROpoOs^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{{O|^O}^O!O^O!P^O!Q^O!SzO!XbO!fpO!p![O!ueO!vgO!wgO!xgO!ygO!zgO!|gO#O|O#R!QO#UwO#f}O#l!PO#q!OO#vhO$VpO$WpO$Y!TO$b!SO$h!VO$i!UO$u!WO$w!XO$|!YO%P!ZO%R!]O%X!^O%[!_O%^!`O%`!aO%b!bO%e!cO%p!dO&jTO&lRO&nQO'[fO~OaZObZOs^Ot^Ou^Ov^Ow!rOx^Oy^Oz^O{^O|^O}^O!O^O!P^O!Q^O!SzO!XbO#O|O#U!oO#f}O#l!PO#q!OO#vhO&jTO&l!eO&n!fO&u!jO~OWcXW&mXZ&mXocXo&mX!V&mX!^&mX!_&mX!a&mX!b&mX!d&mX!e&mX!f&mX!g&mX!h&mX!j&mX!r&mX!u&mX#U&mX$e&mX&jcX&lcX&ncX&t&mX&ucX&u&mX'S^X'U&mX'jcX'j&mX~O!s$zX~P'QOWUXW&sXZUXoUXo&sX!VUX!^UX!_UX!aUX!bUX!dUX!eUX!fUX!gUX!hUX!jUX!rUX!uUX#UUX$eUX&j&sX&l&sX&n&sX&tUX&uUX&u&sX'S^X'UUX'jUX'j&sX~O!s$zX~P)XO&lSO&n!sO~OW!wO&l!vO&n!vO'j&wX~Os^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{^O|^O}^O!O^O!P^O!Q^O!SzOarXbrX!prX#OrX#frX#lrX#qrX#vrX&lrX&nrX~OaZObZO$h#RO$i#QO$u#SO&jTO&l!|O&nUO~P+vO&u#TOW&rXo&rX&j&rX&l&rX&n&rX~O'j&rXY&rXp&rX'O&rX'U&rXZ&rXk&rX&t&rX!V&rX!^&rX!_&rX!a&rX!b&rX!d&rX!e&rX!f&rX!g&rX!h&rX!j&rX!m&rX!r&rX!u&rX#U&rX$e&rX!X&rX#a&rX#d&rX!s&rXm&rX!W&rX'S&rX~P.TOo#VO&jTOW&qX&l&qX&n&qX'j&qXY&qXp&qX'U&qX~Ok&qX&t&qXZ&qX!V&qX!^&qX!_&qX!a&qX!b&qX!d&qX!e&qX!f&qX!g&qX!h&qX!j&qX!m&qX!r&qX!u&qX#U&qX$e&qX&u&qX!X&qX#a&qX#d&qX!s&qXm&qX!W&qX'S&qX~P0nO&jTOa%uXb%uXs%uXt%uXu%uXv%uXw%uXx%uXy%uXz%uX{%uX|%uX}%uX!O%uX!P%uX!Q%uX!S%uX!p%uX#O%uX#f%uX#l%uX#q%uX#v%uX&l%uX&n%uX&u%uX~O&urX~P+vOZaOaZObZOj!ROpoOs^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{^O|^O}^O!O^O!P^O!Q^O!SzO!fpO!ueO!vgO!wgO!xgO!ygO!zgO!|gO#R!QO$VpO$WpO$Y#hO&jTO&l#]O&n#[O'[fOY&zP~O!W#iO~P]O'S#kO~O!V#|O!^#nO!_#oO!a#pO!b#qO!d#sO!e#tO!f#uO!g#vO!h#wO!j#{O!r#xO!u#yO$e#|O&t#lO&u#lO'U#mO~O#U#zO~P7uOZaOaZObZOj!ROpoO!fpO!ueO!vgO!wgO!xgO!ygO!zgO!|gO#R!QO$VpO$WpO$Y#hO&jTO&l3uO&n3rO'[fO~O'Z$RO']$PO~OaZObZO#O$VO#f$WO#l$YO#q$XO#v$UO&l!|O&nUO~O!p$ZO~P:pOo$]O'j$^O!V'TX!^'TX!_'TX!a'TX!b'TX!d'TX!e'TX!f'TX!g'TX!h'TX!j'TX!r'TX!u'TX#U'TX$e'TX&t'TX&u'TX'U'TX~OW$[OY'TX!s'TXm'TXk'TX!W'TX'S'TX~P;fOW'XXo'XX!V'XX!^'XX!_'XX!a'XX!b'XX!d'XX!e'XX!f'XX!g'XX!h'XX!j'XX!r'XX!u'XX#U'XX$e'XX&t'XX&u'XX'U'XX'j'XX~OZ$QXY'XX!s'XXm'XXk'XX!W'XX'S'XX~P=aOZ$_O~O'j$^O~O!s$bO~O&|$dO~Oa&{Xb&{Xs&{Xt&{Xu&{Xv&{Xw&{Xx&{Xy&{Xz&{X{&{X|&{X}&{X!O&{X!P&{X!Q&{X!S&{X!p&{X#O&{X#f&{X#l&{X#q&{X#v&{X&j&{X&l&{X&n&{X~OZ$eO~P?sO&l!vO&n!vO~OaZObZO&jTO&l!|O&nUO&u#TO~OW$oO'j$^O~OZ$eO~O$i#QO~Ow$vO$i$uO&lSO&n!sO~OZ$yO~OZaOaZObZOj!ROpoOs^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{{O|^O}^O!O^O!P^O!Q^O!SzO!XbO!fpO!p![O!ueO!vgO!wgO!xgO!ygO!zgO!|gO#O|O#R!QO#UwO#f}O#l!PO#q!OO#vhO$VpO$WpO$Y4pO$b!SO$h!VO$i!UO$u!WO$w!XO$|5RO%P5TO%R5VO%X!^O%[!_O%^!`O%`!aO%b!bO%e!cO%p!dO&jTO&lRO&nQO'[fO~O#U%PO&l%OO&n%OO~O#U%RO&l%OO&n%OO~O#U%UO~P9TOZ%VO!XbO~OW&sXo&sX&j&sX&l&sX&n&sX&u&sX~OZ^X!X^X~PGsOWcXocX&jcX&lcX&ncX&ucX~OZ^X!X^X~PHcOW%ZO&l!vO&n!vO~Os^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{^O|^O}^O!O^O!P^O!Q^O!SzO&jTOarXbrX&lrX&nrX~O#OrX#frX#lrX#qrX#vrX&urX~PI^OaZObZO#O$VO#f$WO#l$YO#q$XO#v$UO&l!eO&n!fO&u!jO~O&jTO&l!vO&n!vO~OaZObZO&jTO&l!eO&n!fO~O!XbO#U%iO~OZ%jO~O!X%lO#]%oO~Oa&{Xb&{Xs&{Xt&{Xu&{Xv&{Xw&{Xx&{Xy&{Xz&{X{&{X|&{X}&{X!O&{X!P&{X!Q&{X!S&{X#O&{X#f&{X#l&{X#q&{X#v&{X&j&{X&l&{X&n&{X~O!XbO&u&{X~PLyOW%rOZ%sOaTabTa&jTa&lTa&nTa~OsTatTauTavTawTaxTayTazTa{Ta|Ta}Ta!OTa!PTa!QTa!STa!pTa#OTa#fTa#lTa#qTa#vTa$hTa$iTa$uTa&uTaoTa'OTaYTakTa!WTa#UTa~PNtO#O%wO&jTO&l!|O&nUO~Oo#VO&jTOk&}X!V&}X#U&}X~OY&}X!s&}X~P!#pO!V%yOk!UX#U!UXY!UX~Ok%zO#U'aX~O#U%|O~OW%ZO'jgakga&tgaZga!Vga!^ga!_ga!aga!bga!dga!ega!fga!gga!hga!jga!rga!uga#Uga$ega&uga'Uga!XgaYga#aga#dga!sgamga!Wga'Sga~Os^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{^O|^O}^O!O^O!P^O!Q^O!SzO~Oarabra!pra#Ora#fra#lra#qra#vra&lra&nra&ura~P!&xO$i&OO~OaZObZO&j3oO&l!|O&nUO&x&SO~O&t&vP~P!(uOm&VO~Oo&WO&jTO~Oo#VO&jTOWla&lla&nla'jlaYlapla'Ula~Okla&tlaZla!Vla!^la!_la!ala!bla!dla!ela!fla!gla!hla!jla!mla!rla!ula#Ula$ela&ula!Xla#ala#dla!slamla!Wla'Sla~P!)oO&jTOa%uab%uas%uat%uau%uav%uaw%uax%uay%uaz%ua{%ua|%ua}%ua!O%ua!P%ua!Q%ua!S%ua!p%ua#O%ua#f%ua#l%ua#q%ua#v%ua&l%ua&n%ua&u%ua~OW&mXY^XYcXY&mXZ&mXk^Xo&mXpcX!V&mX!^&mX!_&mX!a&mX!b&mX!d&mX!e&mX!f&mX!g&mX!h&mX!j&mX!r&mX!u&mX$e&mX&t&mX&u&mX'OcX'S^X'UcX'U&mX'jcX'j&mX~PHcOWUXYUXY^XY&sXZUXk^XoUXp&sX!VUX!^UX!_UX!aUX!bUX!dUX!eUX!fUX!gUX!hUX!jUX!rUX!uUX$eUX&tUX&uUX'O&sX'S^X'UUX'U&sX'jUX'j&sX~PGsOp&_O&jTO&l&ZO&n&YO'O&]O~OW!wOY&wX'U&wX'j&wX~P!2QOaZObZO&l!|O&nUO~PI^OaZObZO&l!|O&nUO~Ok&cOY&zX~OY&eO~OaZObZO&jTO&l!|O&nUOY&zP~P!&xOk&hO'S#kOY'RX~OY&jO~OY&kO~P7uOY&nO'U&lO'j$^O~O!W&pO~P]O!XbO~P9TOaZObZO&jTO&l!|O&nUO~P!&xOW!wO'j&wX~OaZObZO&jTO&l!|O&nUO~O'Z'WO']$PO~O!X'XO~Op'fO#R'eO&lSO&n!sO&u#TO~Oj'gO~P!6eO#R'iO&lSO&n!sO&u#TO~OY'_P~P9TO!u#yO!V$Ua!^$Ua!_$Ua!a$Ua!b$Ua!d$Ua!e$Ua!f$Ua!g$Ua!h$Ua!j$Ua!r$Ua#U$Ua$e$Ua&t$Ua&u$Ua'U$UaY$Ua!s$Uam$Uak$Ua!W$Ua'S$Ua~O!P'nO~Oi'qO!X'pO#a'rO#d'sO&u!jO~OZ'yO&u!jO~O!X'|O#a'rO~Oi(QO!X(PO#d'sO&u!jO~OW%ZO~OZ$_Oo(VO&jTOW&qX~Oj(_Op'fO&lSO&n!sO&u#TO~O#U(`O~P7uO!X(aO~OW%rO!X(cO~OW%rO#U(eO~OW(fO#U(gO~Os^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{^O|^O}^O!O^O!P^O!Q^O!SzO!p![O#U'_P~P9TO!s(sO#U(rO~P7uO%P(tO~O#U(uO~O#U(vO~O#U(wO~P7uOZ$eOaZObZOj!ROpoO!vgO!wgO!xgO!ygO!zgO!|gO#R!QO&jTO&l(yO&n(xO'[fO~P!&xO%g)SO%k)TOZ%daa%dab%daj%dap%das%dat%dau%dav%daw%dax%day%daz%da{%da|%da}%da!O%da!P%da!Q%da!S%da!X%da!f%da!p%da!u%da!v%da!w%da!x%da!y%da!z%da!|%da#O%da#R%da#U%da#f%da#l%da#q%da#v%da$V%da$W%da$Y%da$b%da$h%da$i%da$u%da$w%da$|%da%P%da%R%da%X%da%[%da%^%da%`%da%b%da%e%da%p%da&d%da&j%da&l%da&n%da'[%da!W%da$}%da&u%da$^%da~O#U)WO~P7uOZ%jO~P!#pO#U)YO~O#]%oO!X'ba#U'ba~O!XbO#U)]O~Oi)aOk#YX&t#YX~Ok)cO&t'cX~O&t)eO~OZaOaZObZOj)qOp)pOs^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{{O|^O}^O!O^O!P^O!Q^O!SzO!XbO!fpO!p![O!ueO!vgO!wgO!xgO!ygO!zgO!|gO#O|O#R!QO#UwO#f}O#l!PO#q!OO#vhO$VpO$WpO$Y4qO$b!SO$h!VO$i!UO$u!WO$w!XO$|5SO%P5UO%R5WO%X!^O%[!_O%^!`O%`!aO%b!bO%e!cO%p!dO&jTO&lRO&nQO&u#TO'[fO~O!W)lO~P!DeO!X%lO~O!X)xOY'nP~P9TOo#VO&jTOk&}a!V&}a#U&}aY&}a!s&}a~O!X*PO~P9TOk%zO#U'aa~OW%rO#U*XO~OW%ZOk&wX&t&wXY&wX'U&wX#U&wX~O!X&wX#a&wX#d&wX~P!IyOaZObZO&j3oO&l!|O&nUO~O&x*ZO~P!JlOi*]Oj*]OkhX&thX~Ok*^O&t&vX~O&t*`O~Om*aO~OW&mXY^Xk^Xo^X&j^X~OWUXY^Xk^Xo^X&j^X~O&jTO'O*cO~OW*dO~OW%ZOp*eO&lSO&n!sOYga'Uga'jga~OW%ZO&jTO&l!vO&n!vO'O*cO~Ok&cOY&za~OW%ZO&jTO&l!vO&n!vO'O&]O~OY*kO~Ok&hOY'Ra~OY*pO'U&lO~O#U]iY]i!s]im]ik]i!W]i~P7uO!_#oO!f#uO!g#vO!h#wO!j#{O!u#yO&t#lO&u#lO!V!]i!a!]i!b!]i!d!]i!e!]i!r!]i#U!]i$e!]i'U!]iY!]i!s!]im!]ik!]i!W!]i~O!^!]i~P# XO!f#uO!g#vO!u#yO!V!]i!^!]i!_!]i!a!]i!b!]i!d!]i!e!]i!j!]i!r!]i#U!]i$e!]i&t!]i&u!]i'U!]iY!]i!s!]im!]ik!]i!W!]i~O!h#wO~P#!vO!^#nO!_#oO!d#sO!e#tO!f#uO!g#vO!h#wO!j#{O!u#yO&t#lO&u#lO'U#mO!V!]i!b!]i!r!]i#U!]i$e!]iY!]i!s!]im!]ik!]i!W!]i~O!a!]i~P#$eO!a#pO~P#$eO!^#nO~P# XO!^#nO!_#oO!f#uO!g#vO!h#wO!j#{O!u#yO&t#lO&u#lO'U#mO!V!]i!a!]i!b!]i!d!]i!r!]i#U!]i$e!]iY!]i!s!]im!]ik!]i!W!]i~O!e#tO~P#&bO!e!]i~P#&bO!u#yO!V!]i!^!]i!_!]i!a!]i!b!]i!d!]i!e!]i!f!]i!h!]i!j!]i!r!]i#U!]i$e!]i&t!]i&u!]i'U!]iY!]i!s!]im!]ik!]i!W!]i~O!g#vO~P#(WO!g!]i'S!]i~P#(WO!h!]i~P#!vO!s*sO~P7uO!m*uO&l!vO&n!vOZ&wX!V&wX!^&wX!_&wX!a&wX!b&wX!d&wX!e&wX!f&wX!g&wX!h&wX!j&wX!r&wX!u&wX$e&wX&u&wX!s&wXm&wX!W&wX'S&wX~P!IyOaZObZO&l!|O&nUO!prX~PI^OZ*wO!V!ii!^!ii!_!ii!a!ii!b!ii!d!ii!e!ii!f!ii!g!ii!h!ii!j!ii!r!ii!u!ii#U!ii$e!ii&t!ii&u!ii'U!iiY!ii!s!iim!iik!ii!W!ii'S!ii~O#U$diY$di!s$dim$dik$di!W$di~P7uOaZObZO!W*|O#O|O#f}O#l!PO#vhO&jTO&l!|O&nUO~P!&xO#U*}O~OW#}iZ$QXo#}i!V#}i!^#}i!_#}i!a#}i!b#}i!d#}i!e#}i!f#}i!g#}i!h#}i!j#}i!r#}i!u#}i#U#}i$e#}i&t#}i&u#}i'U#}i'j#}iY#}i!s#}im#}ik#}i!W#}i'S#}i~OW+cO'j+dO~Om+eO~P7uO#R+fO&lSO&n!sO~Ok+gOY'_X#U'_X~P7uOY+iO~O!W+kO~P%WO!X'pO~O!X'pO#d'sO~O!X'pO#a'rO#d'sO~Oi'qO!X'pO#a'rO#d'sO~OaZObZO&jTO&l!|O&nUOY'fP~P!&xO!X+tO#a'rO~OZ'yO~O&jTO&l!vO&n!vO!W'hP#U'hP~P!&xO!X'|O~OaZObZO!W,QO#O|O#U,OO#f}O#l!PO#q!OO#vhO&jTO&l!|O&nUO&u!jO~P!&xO!X(PO~O!X(PO#d'sO~Oi(QO!X(PO#d'sO~Om&VO~P9TOo,TO&jTO~Oo#VO!X*PO&jTOW$Si!V$Si!^$Si!_$Si!a$Si!b$Si!d$Si!e$Si!f$Si!g$Si!h$Si!j$Si!r$Si!u$Si#U$Si$e$Si&t$Si&u$Si'U$Si'j$SiY$Si!s$Sim$Sik$Si!W$Si'S$Si~OWla~P#6XO!X'pOW'^io'^i!V'^i!^'^i!_'^i!a'^i!b'^i!d'^i!e'^i!f'^i!g'^i!h'^i!j'^i!r'^i!u'^i#U'^i$e'^i&t'^i&u'^i'U'^i'j'^iY'^i!s'^im'^ik'^i!W'^i'S'^i~OZ$_Oo#VO&jTOW&qX~OW+cO~OZaOaZObZOj!ROpoOs^Ot^Ou^Ov^Ow^Ox^Oy^Oz,bO{{O|^O}^O!O^O!P^O!Q^O!SzO!XbO!fpO!p![O!ueO!vgO!wgO!xgO!ygO!zgO!|gO#O|O#R!QO#UwO#f}O#l!PO#q!OO#vhO$VpO$WpO$Y!TO$^,cO$b!SO$h!VO$i!UO$u!WO$w!XO$|!YO%P!ZO%R!]O%X!^O%[!_O%^!`O%`!aO%b!bO%e!cO%p!dO&jTO&lRO&nQO'[fO~O!W,aO~P#:jOZ%Yia%Yib%Yij%Yip%Yis%Yit%Yiu%Yiv%Yiw%Yix%Yiy%Yiz%Yi{%Yi|%Yi}%Yi!O%Yi!P%Yi!Q%Yi!S%Yi!V$Xi!X%Yi!^$Xi!_$Xi!a$Xi!b$Xi!d$Xi!e$Xi!f%Yi!g$Xi!h$Xi!j$Xi!p%Yi!r$Xi!u%Yi!v%Yi!w%Yi!x%Yi!y%Yi!z%Yi!|%Yi#O%Yi#R%Yi#U%Yi#f%Yi#l%Yi#q%Yi#v%Yi$V%Yi$W%Yi$Y%Yi$b%Yi$e$Xi$h%Yi$i%Yi$u%Yi$w%Yi$|%Yi%P%Yi%R%Yi%X%Yi%[%Yi%^%Yi%`%Yi%b%Yi%e%Yi%p%Yi&j%Yi&l%Yi&n%Yi&t$Xi'U$Xi'[%Yi!W%Yi$}%Yi~O&d%Yi&u$Xi$^%Yi~P#>oO$l,gO$n,hO$p,hO$q,iO$r,jO~O!W,fO~P#CyO$x,kO&lSO&n!sO~OW%rO#U,lO~OW,mO#U,lO~OZ${ia${ib${ij${ip${is${it${iu${iv${iw${ix${iy${iz${i{${i|${i}${i!O${i!P${i!Q${i!S${i!X${i!f${i!p${i!u${i!v${i!w${i!x${i!y${i!z${i!|${i#O${i#R${i#U${i#f${i#l${i#q${i#v${i$V${i$W${i$Y${i$b${i$h${i$i${i$u${i$w${i$|${i%P${i%R${i%X${i%[${i%^${i%`${i%b${i%e${i%p${i&j${i&l${i&n${i'[${i!W${i~O$},nO&d${i$^${i~P#EOOaZObZO!p$ZO&l!|O&nUO~O#U,rO~P9TO#U,sO~OW&mXY&mXZ&mXo&mX#U&mX'jcX'j&mX~PHcOWUXYUXZUXoUX#UUX'jUX'j&sX~PGsOW$[Oo$]O'j$^O~OW'XXY%nXo'XX#U%nX'j'XX~OZ$QX~P#KXOY,zO#U,xO~O%g)SO%k)TOZ%dia%dib%dij%dip%dis%dit%diu%div%diw%dix%diy%diz%di{%di|%di}%di!O%di!P%di!Q%di!S%di!X%di!f%di!p%di!u%di!v%di!w%di!x%di!y%di!z%di!|%di#O%di#R%di#U%di#f%di#l%di#q%di#v%di$V%di$W%di$Y%di$b%di$h%di$i%di$u%di$w%di$|%di%P%di%R%di%X%di%[%di%^%di%`%di%b%di%e%di%p%di&d%di&j%di&l%di&n%di'[%di!W%di$}%di&u%di$^%di~OZ,}O~O%g)SO%k)TOZ%lia%lib%lij%lip%lis%lit%liu%liv%liw%lix%liy%liz%li{%li|%li}%li!O%li!P%li!Q%li!S%li!X%li!f%li!p%li!u%li!v%li!w%li!x%li!y%li!z%li!|%li#O%li#R%li#U%li#f%li#l%li#q%li#v%li$V%li$W%li$Y%li$b%li$h%li$i%li$u%li$w%li$|%li%P%li%R%li%X%li%[%li%^%li%`%li%b%li%e%li%p%li&d%li&j%li&l%li&n%li'[%li!W%li$}%li&u%li$^%li~Oo#VO&jTO!X'da#U'da#]'da~O#U-TO~Oi)aOk#Ya&t#Ya~Ok)cO&t'ca~O#]%oO!X'bi#U'bi~OW%ZO~P!2QO!W-^O~P]O!W-^O~P!DeOW-aO~P;fOZ$_O~P=aOW$oOZ$_O'j$^O~Oj-cOp-cO~Ok-dO!X'eX#d'eX#U'eX~OY&oXk&oX!W&oX#U&oX~P7uO!V-fOW'XXY'XXZ$QXo'XX!^'XX!_'XX!a'XX!b'XX!d'XX!e'XX!f'XX!g'XX!h'XX!j'XX!r'XX!u'XX$e'XX&t'XX&u'XX'U'XX'j'XX~O!X)xO!W'mP~P9TOY&oXa%sXb%sX&j%sX&l%sX&n%sXk&oX!W&oX#U&oX~Ok-iOY'nX~OY-kO~O!X*PO!W'QP~P9TOk'PX#U'PX!W'PXY'PX~P7uO&xTa~PNtOi*]Oj*]Okha&tha~Ok*^O&t&va~Op-tO~OW-uO~O&jTO'O-vO~O!u#yO!V$cq!^$cq!_$cq!a$cq!b$cq!d$cq!e$cq!f$cq!g$cq!h$cq!j$cq!r$cq#U$cq$e$cq&t$cq&u$cq'U$cqY$cq!s$cqm$cqk$cq!W$cq'S$cq~OW%ZO!m*uO&l!vO&n!vO~OaZObZO!m*uO!p-}O&jTO&l!|O&nUOY'WP~P!&xOW%ZO&l.PO&n.OO~OaZObZO#O$VO#f$WO#l$YO#v$UO&l!|O&nUO~OaZObZO!W.UO#O|O#f}O#l!PO#vhO&jTO&l!|O&nUO~P!&xOp.dO&lSO&n!sO&u#TO~O#R.gO&lSO&n!sO&u#TO~Ok+gOY'_a#U'_a~O!W.kO~P%WOW%ZO&jTO&l!vO&n!vO'O.lO~Ok.pOY'fX~OY.rO~O!W.xO~P%WO!X+tO~OZ$_O!X'pOk#sX!W#sX#U#sX~Ok.|O!W'hX#U'hX~O!W/PO#U/OO~O&u!jO~P:pOaZObZO!W/TO#O|O#U,OO#f}O#l!PO#q!OO#vhO&jTO&l!|O&nUO&u!jO~P!&xOm/UO~P7uOm*aO~P9TO!X*POW$Sqo$Sq!V$Sq!^$Sq!_$Sq!a$Sq!b$Sq!d$Sq!e$Sq!f$Sq!g$Sq!h$Sq!j$Sq!r$Sq!u$Sq#U$Sq$e$Sq&t$Sq&u$Sq'U$Sq'j$SqY$Sq!s$Sqm$Sqk$Sq!W$Sq'S$Sq~OWli~P$6OOo#VO!X*PO&jTOW$Sq!V$Sq!^$Sq!_$Sq!a$Sq!b$Sq!d$Sq!e$Sq!f$Sq!g$Sq!h$Sq!j$Sq!r$Sq!u$Sq#U$Sq$e$Sq&t$Sq&u$Sq'U$Sq'j$SqY$Sq!s$Sqm$Sqk$Sq!W$Sq'S$Sq~OWla~P$8PO!X'pOW'^qo'^q!V'^q!^'^q!_'^q!a'^q!b'^q!d'^q!e'^q!f'^q!g'^q!h'^q!j'^q!r'^q!u'^q#U'^q$e'^q&t'^q&u'^q'U'^q'j'^qY'^q!s'^qm'^qk'^q!W'^q'S'^q~O!s/^O'S/]O~O!W/`O~P#:jO!s$]X'S$]X~P?sOaZObZOj!ROpoOs^Ot^Ou^Ov^Ow^Ox^Oy^O{^O|^O}^O!O^O!P^O!Q^O!SzO!vgO!wgO!xgO!ygO!zgO!|gO#R!QO$Y#hO&jTO'[fO~OZ4oOz/eO!f4iO!u4hO$V4iO$W4iO&l3wO&n3tO~P$<hO!W/iO~P#CyOw/mO$m/mO&lSO&n!sO~O#U/pO~O$x/qO&lSO&n!sO~O!V%yO!s/sOk!UX#U!UX~O#U/uO~P7uO#U/uO~P9TO#U/xO~P7uO#U/yO~O!V/zO~OY/}OZ$eOaZObZOj!ROpoO!vgO!wgO!xgO!ygO!zgO!|gO#R!QO&jTO&l(yO&n(xO'[fO~P!&xOY/}O#U0OO~O%g)SO%k)TOZ%lqa%lqb%lqj%lqp%lqs%lqt%lqu%lqv%lqw%lqx%lqy%lqz%lq{%lq|%lq}%lq!O%lq!P%lq!Q%lq!S%lq!X%lq!f%lq!p%lq!u%lq!v%lq!w%lq!x%lq!y%lq!z%lq!|%lq#O%lq#R%lq#U%lq#f%lq#l%lq#q%lq#v%lq$V%lq$W%lq$Y%lq$b%lq$h%lq$i%lq$u%lq$w%lq$|%lq%P%lq%R%lq%X%lq%[%lq%^%lq%`%lq%b%lq%e%lq%p%lq&d%lq&j%lq&l%lq&n%lq'[%lq!W%lq$}%lq&u%lq$^%lq~Oo#VO&jTO!X'di#U'di#]'di~O'U&lOk#Za&t#Za~O#]%oO!X'bq#U'bq~OW%ZOp*eO&lSO&n!sO~O!W0[O~P]Oj0_O~P!6eO#U0`O~Ok-dO!X'ea#d'ea#U'ea~O!X)xO~P9TOk0eO!W'mX~O!W0gO~Ok-iOY'na~Ok0kO!W'QX~O!W0mO~Op0nO~O!u#yO!V$cy!^$cy!_$cy!a$cy!b$cy!d$cy!e$cy!f$cy!g$cy!h$cy!j$cy!r$cy#U$cy$e$cy&t$cy&u$cy'U$cyY$cy!s$cym$cyk$cy!W$cy'S$cy~O!^#nO!_#oO!a#pO!b#qO!d#sO!e#tO!f#uO!g#vO!h#wO!j#{O!r#xO!u#yO&t#lO&u#lO'U#mO~O!V!qy#U!qy$e!qyY!qy!s!qym!qyk!qy!W!qy~P$J}Ok0pOY'WX~OZ*wO~OY0rO~Ok^Xo^X!V^X#U^X&j^X~OZ&mX~P$MOOZUX~P$MOO#U0tO~OZ0uO~OW#}yZ$QXo#}y!V#}y!^#}y!_#}y!a#}y!b#}y!d#}y!e#}y!f#}y!g#}y!h#}y!j#}y!r#}y!u#}y#U#}y$e#}y&t#}y&u#}y'U#}y'j#}yY#}y!s#}ym#}yk#}y!W#}y'S#}y~O#R1RO&lSO&n!sO~OY%{ak%{a#U%{a~P7uO&jTO'O1TO~OW%ZO&jTO&l!vO&n!vO'O1TO~Ok.pOY'fa~OZ%jO!XbO~O!W1[O~P%WO!X'pOk#sa!W#sa#U#sa~OZ$_O!X'pOk#sa!W#sa#U#sa~O&jTO&l!vO&n!vOk&UX!W&UX#U&UX~P!&xOk.|O!W'ha#U'ha~O!W#tX~P%WO!W1bO~Om1cO~P7uO!X*POW$Syo$Sy!V$Sy!^$Sy!_$Sy!a$Sy!b$Sy!d$Sy!e$Sy!f$Sy!g$Sy!h$Sy!j$Sy!r$Sy!u$Sy#U$Sy$e$Sy&t$Sy&u$Sy'U$Sy'j$SyY$Sy!s$Sym$Syk$Sy!W$Sy'S$Sy~OWli~P%%UO!X'pOW'^yo'^y!V'^y!^'^y!_'^y!a'^y!b'^y!d'^y!e'^y!f'^y!g'^y!h'^y!j'^y!r'^y!u'^y#U'^y$e'^y&t'^y&u'^y'U'^y'j'^yY'^y!s'^ym'^yk'^y!W'^y'S'^y~O!XbO$b!SO~P9TOW!wO!m*uO&l!vO&n!vOZ&wX'j&wX~O!V4TO!^3yO!_3zO!a3{O!b3|O!d4OO!e4PO!f4QO!g4RO!h4SO!j#{O!r4rO!u#yO$e4TO&t#lO&u#lO'U#mO~Ok1gO!s'lX'S'lX~P%)oOZ*wO'j$^O~Ok1iO!s'kX$_'kX'S'kX~Ok1gOa&{Xb&{Xs&{Xt&{Xu&{Xv&{Xw&{Xx&{Xy&{Xz&{X{&{X|&{X}&{X!O&{X!P&{X!Q&{X!S&{X!s'lX&j&{X&l&{X&n&{X'S'lX~O$_1kO!s$]a'S$]a~OW%rO#U1lO~OW%rO$o1qO&lSO&n!sO#U'pP~OW%rO$s1rO~O#U1sO~O!V%yO!s1uOk!UX#U!UX~OY1wO~O#U1xO~P7uO!V1zO~OY1{OZ$eOaZObZOj!ROpoO!vgO!wgO!xgO!ygO!zgO!|gO#R!QO&jTO&l(yO&n(xO'[fO~P!&xOW%ZO'r1}O&l%iX&n%iX~O'r&rX~P.TOo#VO&jTOW&qX&l&qX&n&qX~O'r&qX~P%0hO'U&lOk#Zi&t#Zi~O!W2SO~P]Oj2TO&lSO&n!sO~OW+cOZ$_O'j+dO~O#U2VO~O!X)xOk&[X!W&[X~P9TOk0eO!W'ma~O!V-fO~O!X*POk%vX!W%vX~P9TOk0kO!W'Qa~OaZObZO!m*uO!p-}O&jTO&l!|O&nUO~P!&xOk0pOY'Wa~OY2^O~O#U2_O~OZ2`O~O&jTO'O2gO~O!X'pOk#si!W#si#U#si~O!W#ta~P%WOZ4oOaZObZOj!ROpoO!f4iO!u4hO!vgO!wgO!xgO!ygO!zgO!|gO#R!QO$V4iO$W4iO$Y#hO&jTO&l3vO&n3sO'[fO~Oz2kO~P%4qOk1gO!s'la'S'la~Ok1iO!s'ka$_'ka'S'ka~OW%rO#U2qO~OW%rOk2rO#U'pX~OY2vO~P7uOY2xO~OY%nq#U%nq~P7uO'r1}O&l%ia&n%ia~Oo#VO&jTOWla&lla&nla~O'rla~P%7|OY3OO~O#U3RO~Oo#VOz3VO#U3UO&jTO~OY3WO~Ok&Za!s&Za'S&Za~P%)oO!V&pX!^&pX!_&pX!a&pX!b&pX!d&pX!e&pX!f&pX!g&pX!h&pX!j&pX!r&pX!s$]q!u&pX$e&pX&t&pX&u&pX'S$]q'U&pX~Ok2rO#U'pa~O#U3]O~OW%rOk2rO#U'qX~OY3_O~P7uOY3`O~OY%ny#U%ny~P7uOW%ZO&l&ba&n&ba'r&ba~OY3bO~O#U3cO~Oo#VOz3fO#U3eO&jTO~OW%rOk&`a#U&`a~Ok2rO#U'qa~OW%ZO&l&bi&n&bi'r&bi~O#U3jO~Oo#VOz3kO#U3jO&jTO~O#U3lO~O#U3nO~O&j&qX'O&qX~P0nO&jla'Ola~P!)oO!s&mXY&mXm&mXk&mX!W&mX~P'QOWcXW&mXZ&mXk&mXocXo&mX!V&mX!^&mX!_&mX!a&mX!b&mX!d&mX!e&mX!f&mX!g&mX!h&mX!j&mX!r&mX!s&mX!u&mX$e&mX&jcX&t&mX&ucX&u&mX'S^X'S&mX'U&mX'jcX'j&mX~OZcX!mcX&lcX&ncX~P%>pO!sUXYUXmUXkUX!WUX~P)XOWUXW&sXZUXkUXoUXo&sX!VUX!^UX!_UX!aUX!bUX!dUX!eUX!fUX!gUX!hUX!jUX!rUX!sUX!uUX$eUX&j&sX&tUX&uUX&u&sX'SUX'S^X'UUX'jUX'j&sX~OZ&sX!m&sX&l&sX&n&sX~P%AeO!XbO~P%4qOk]i!s]i'S]i~P%)oO!_3zO!f4QO!g4RO!h4SO!j#{O!u#yO&t#lO&u#lOk!]i!V!]i!a!]i!b!]i!d!]i!e!]i!r!]i!s!]i$e!]i'S!]i'U!]i~O!^!]i~P%DZO!f4QO!g4RO!u#yOk!]i!V!]i!^!]i!_!]i!a!]i!b!]i!d!]i!e!]i!j!]i!r!]i!s!]i$e!]i&t!]i&u!]i'S!]i'U!]i~O!h4SO~P%EoO!^3yO!_3zO!d4OO!e4PO!f4QO!g4RO!h4SO!j#{O!u#yO&t#lO&u#lO'U#mOk!]i!V!]i!b!]i!r!]i!s!]i$e!]i'S!]i~O!a!]i~P%GTO!a3{O~P%GTO!^3yO~P%DZO!^3yO!_3zO!f4QO!g4RO!h4SO!j#{O!u#yO&t#lO&u#lO'U#mOk!]i!V!]i!a!]i!b!]i!d!]i!r!]i!s!]i$e!]i'S!]i~O!e4PO~P%HwO!e!]i~P%HwO!g4RO!u#yOk!]i!V!]i!^!]i!_!]i!a!]i!b!]i!d!]i!e!]i!h!]i!j!]i!r!]i!s!]i$e!]i&t!]i&u!]i'S!]i'U!]i~O!f!]i~P%JdO!h!]i~P%EoOk$di!s$di'S$di~P%)oO!V$Xi!^$Xi!_$Xi!a$Xi!b$Xi!d$Xi!e$Xi!g$Xi!h$Xi!j$Xi!r$Xi$e$Xi%P%Yi&t$Xi'U$Xi$}%Yi~O!f$Xi!u$Xi#U$Xi&u$Xi~P%L^O&u%Yi~P#>oO!j#{O!u#yO&t#lO&u#lO'U#mO~O!^3yO!_3zO!a3{O!b3|O!d4OO!e4PO!f4QO!g4RO!h4SO!r4rOk!qy!V!qy!s!qy$e!qy'S!qy~P%MyO'S3xO~OY4UO'U&lO'j$^O~OY4dO'U&lO~O!s4eO~P7uOZaOaZObZOj!ROpoOs^Ot^Ou^Ov^Ow^Ox^Oy^Oz^O{{O|^O}^O!O^O!P^O!Q^O!SzO!XbO!fpO!p![O!ueO!vgO!wgO!xgO!ygO!zgO!|gO#O|O#R!QO#UwO#f}O#l!PO#q!OO#vhO$VpO$WpO$Y4qO$b!SO$h!VO$i!UO$u!WO$w!XO$|5SO%P5UO%R5WO%X!^O%[!_O%^!`O%`!aO%b!bO%e!cO%p!dO&jTO&lRO&nQO'[fO~O!s4sO~O!s4tO~O$}4}O%P${i~O$}5OO&u${i~P#EOO!wQ!vP!g&f&l'[!z~",goto:"$)W'rPPPP's(f,}1RP(fPP1h1l3z8s;aPP;f?bCVFxGfJXPPPJ_PNQPP! Y! cPPPPPPPPPPPPPP!#^P! Y!$xPPP!%d!%w!(X!){PP!,ZPP!-[PPPPP!){P!.X!.`P!.X!.pP!){PP!){PPPPPP!.vP!1YP!3l!1YP!6t!7sP!8t!9O!9^!:R!:X!:_P!:n!;s!;}P!<m!<vP!:nP!=l!=v!=|!>[!:nP!>`!>j!;k!?PP!@Q!@[!@b!:nP!@e!@k!8t!8t!@o!@y!AP!1Y!1Y!Ce!1Y!1Y!FW!){PP!){P!F^!Fj!FnPP!Fr!FrP!){!GhP!Ix!JRPP!JX!JbPPPPPPPP'sP'sPP!Jf!KX!JfPP!JfP!JfP!LU!L_!Jf!MT!JfP!Jf!JfP!JfP!JfP!JfP!Jf!JfP!M^P!Md!Mg!MmP!Jf!My!M|!JfPP!NU!Nl#&P#&V#'u#'{#(R#(X#(_#(e#(k#(y#)P#)_#)e#)k#)q#)w#)}#*T#*Z#*e#*k#*q#*x#+O#+U#+[#+b#+l#+v#+|PPP#,S!Jf#-ZP#1tP#2{P#6Z#6p#;^#@a#DbPP#HW#HZP#Kh#Kn#KvP#MbP#Nd#Nm#NpP!GhP#Nt$ T$ W!1YPPP$#n$&U$&e$&q$'Z$'l$'o$'{$(T$(W$([$(_P$(m$(p$(s$(v$(y$(}$)T!auOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5O){sOPW[_abepy!Q!S!^!_!b!d!h!j!k!q!w!x#T#W#X#Y#^#_#c#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$O$]$_$b$e$l$m$n$w$x$y$z${%V%Z%[%c%g%j%l%o%s%v%x%y&R&^&b&c&f&l&n'P'X'e'p'q'r's'y'|(P(Q(V(W(X(Z([(](^(a(n(s)X)a)c)j)k)m)n)x*P*]*^*h*p*s*w*{+a+b+g+j+p+t+|,P,T,Y,[,],`,c,n,r,s,x,}-S-_-`-d-f.m.o.p.w.|/O/]/s/u/z0O0S0]0e0k0p1U1a1g1i1k1u1x1z1|1}2P2^2|3T3V3W3f3h3k3p3q3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5O%flOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%l%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s-_-`-f/]/s/u/z0]0e0k1g1k1u1x1z3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5Ov!uT!U!W!X#Q#S$u$v&O,g,h,i,j/l/n1q1r2r3oQ$ShS&`#^)jQ'[$UU'b$[$o-aQ'i$^W(|%V,x0O1|U)u%r(f,mQ)w%sS*f&a-]U+_'d.f0^Q+f'jQ.R*xQ.c+cQ.g+dQ0h-iQ0w.SR1R.hw!uT!U!W!X#Q#S$u$v&O,g,h,i,j/l/n1q1r2r3oT%t!t*Y%irOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s-_-`-f/]/s/u/z0]0e0k1g1k1u1x1z3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5O$lcObepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,n,r,s-_-`-f/]/s/u/z0]0e0k1k1u1x1z3V3f3k4r4s4t4u4v4w4x4y4z4{4|4}5O^!mP!i!q'p+j/O1a|!xV![#^$T$Z%z&]&b&f(l(z)j*c*x+p,p,w-v.S.o0T2RS#da4oQ$g|Q$h}Q$i!OQ$j!PW%[!g%_+{/RS%b!j)cQ%h!kQ']$VQ'^$WQ'_$XQ'`$YQ)b%cS)f%f)hQ*l&hS*t'O/aS+w'|.|Q-y*vS.t+t.wQ.{+xQ0s-}Q1S.lQ1X.sQ2f1TQ3Y2gw4g,c1g3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i$pcOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,n,r,s-_-`-f/]/s/u/z0]0e0k1k1u1x1z3V3f3k4o4r4s4t4u4v4w4x4y4z4{4|4}5OU%k!m.t1XS)X%[)fQ)i%hw4g,c1g3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4iV#ca%j4o(WYOPWabeipy!Q!S!^!_!b!d!i!k!q#T#_#`#c#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$O$]$_$b$e$m$n$w$x$y$z${%V%g%j%l%o%s%y&R&c&l&n'P'Q'X'e'p'q'r's'y(P(Q(V(^(a(m(n(s)O)a)k)m)n)x*P*]*^*p*s*w*y*{+b+g+j+q+t+|+},P,T,`,c,n,r,s,x-_-`-d-f.p.s.w/O/]/s/u/z0O0]0e0k0p1a1g1i1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OS%u!w%ZQ)}%vX0R,}0U1}2|(WYOPWabeipy!Q!S!^!_!b!d!i!k!q#T#_#`#c#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$O$]$_$b$e$m$n$w$x$y$z${%V%g%j%l%o%s%y&R&c&l&n'P'Q'X'e'p'q'r's'y(P(Q(V(^(a(m(n(s)O)a)k)m)n)x*P*]*^*p*s*w*y*{+b+g+j+q+t+|+},P,T,`,c,n,r,s,x-_-`-d-f.p.s.w/O/]/s/u/z0O0]0e0k0p1a1g1i1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OX0R,}0U1}2|(aZOPWabeipy!Q!S!^!_!b!d!i!k!q#T#_#`#c#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$O$]$_$b$e$m$n$w$x$y$z${%V%g%j%l%o%s%y&R&c&l&n'P'Q'X'e'p'q'r's'y(P(Q(V(^(a(m(n(s)O)a)k)m)n)x*P*]*^*p*s*w*y*{+b+g+j+q+t+|+},P,T,`,c,n,r,s,x,}-_-`-d-f.p.s.w/O/]/s/u/z0O0U0]0e0k0p1a1g1i1k1u1x1z1|1}2|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OS#UY0RS$n!Q'eS'd$[$oQ'j$^S)r%l)nQ.f+cQ.h+dR0^-a&aXOabepy!S!^!_!b!d#T#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$]$_$b$e$w$x$y$z${%V%l%o%s%y&l&n'q'r's(Q(V(a(n(s)a)m)n)x*P*]*^*p*s*w+g,T,`,c,n,r,s,x-_-`-d-f/]/s/u/z0O0]0e0k0p1g1i1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OQ&T#TR-q*^(a]OPWabeipy!Q!S!^!_!b!d!i!k!q#T#_#`#c#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$O$]$_$b$e$m$n$w$x$y$z${%V%g%j%l%o%s%y&R&c&l&n'P'Q'X'e'p'q'r's'y(P(Q(V(^(a(m(n(s)O)a)k)m)n)x*P*]*^*p*s*w*y*{+b+g+j+q+t+|+},P,T,`,c,n,r,s,x,}-_-`-d-f.p.s.w/O/]/s/u/z0O0U0]0e0k0p1a1g1i1k1u1x1z1|1}2|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OW#X[(]+a,]S%x!x%[U&X#X2P3qQ(X$lQ*O%xQ,U(XQ,X(ZQ,Y([Q-S)XQ/X,YQ/Z,[Q0X-SQ2P0SW3S2^3T3W3hR3q3pW#aa#c%j4oR*i&c!`iOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5O[!iP!q'p+j/O1aY#`a#c%j&c4oY'Q#{*w,c0p1iQ(m$yW)O%V,x0O1|S*y'X*{S+q'y.pS+x'|.|S+}(P,PS.s+t.wR0U,}$R^OPW`aby!_!h!q#O#_#c#j#{$b$w$x$y$z${%V%j%l&c'P'X'p'y'|(P(a)k)m)n*w*{+j+t,P,`,c,n,x,}-_-`.p.w.|/O0O0]0p1a1i1|4o4s4t4u4v4w4x4y4z4{4|4}5Oh!zV![!g$T$Z%_(l*x+{,p.S/RQ*T%zQ*b&]Q-s*cR0o-vU*R%y*P0kS,V(X(ZW/W,U,X,Y,[T1d/X/Z$pcOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,n,r,s-_-`-f/]/s/u/z0]0e0k1k1u1x1z3V3f3k4o4r4s4t4u4v4w4x4y4z4{4|4}5Ow4g,c1g3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i!`wOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5O`!oP!q'p+j+t.w/O1aQ%W!cQ%i!lQ%q!rS&r#k3xQ'o$fQ)V%XQ)]%`Q-P)TQ0V-OQ1Y.tQ1f/]R2h1X%iqOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s-_-`-f/]/s/u/z0]0e0k1g1k1u1x1z3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5O!`#od#f$p$|%T%Y&q&s&u&v&w&x&y&}'U'h'k)v*Q,S,q,t-x.i/V/w1t1y2w2z4ni3z/b2j2o4V4W4Y4Z4[4]4^4a4f![#rd#f$p$|%T%Y&q&u&v&x&y&}'U'h'k)v*Q,S,q,t-x.i/V/w1t1y2w2z4ne3}/b2j2o4V4Y4Z4]4^4a4fZ'S#{*w,c0p1iS*t'O/aQ-y*vQ-z*wQ0s-}R2[0pQ-z*wR2[0p%qgOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%V%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s,x-_-`-f/]/s/u/z0O0]0e0k1g1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5O%qoOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%V%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s,x-_-`-f/]/s/u/z0O0]0e0k1g1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5O%poOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%V%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s,x-_-`-f/]/s/u/z0O0]0e0k1g1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OQ$f{Q$q!TQ$w!YQ$x!ZQ&o#hQ,u(tQ4k4pQ4l4qQ4u5RQ4v5SQ4w5TR4x5UQ$`mS(Y$l+aQ+^'cS,Z([(]S-b)p)qQ.b+`Q.z+wQ/[,]Q0a-cQ1P.eQ1^.{Q2U0_Q2e1QR3Q2TQ't$gY+P']'u'v'w'xQ,W(YW.V+Q+R+S+TQ.y+wQ/Y,ZU0x.W.X.YS1].z.{Q1e/[S2a0y0zQ2i1^R3X2ba!oP!q'p+j+t.w/O1a`!oP!q'p+j+t.w/O1aT,O(P,Pd!kP!i!q'p+j+t.s.w/O1aQ'x$gQ'{$hQ(U$jQ+T']Q+V'^Q+]'`V+|(P+},PQ%d!jR-X)cQ)`%bR-W)bQ%n!nQ)Z%^Q)_%aQ-Z)gR0Z-[!`uOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5O`!oP!q'p+j+t.w/O1aS*z'X*{T,O(P,PQ'w$gS+S']'xR.Y+TQ'v$gQ(O$iU+R']'w'xQ+X'_Q+v'zS.X+S+TQ.[+UQ0z.YR0|.]Q+n'rQ+o'sR,R(QQ'u$gQ(S$jW+Q']'v'w'xU+Z'`(T(UU.W+R+S+TS.`+[+]S0y.X.YQ1O.aR2b0zQ'z$hS+U'^'{R.]+VQ+r'yR1V.pQ+u'zS.Z+U+vS0{.[.]R2c0|T.u+t.wQ(T$jS+['`(UR.a+]Q(R$jW+Y'`(S(T(UU._+Z+[+]S0}.`.aR2d1O!`uOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5O`!oP!q'p+j+t.w/O1aT,O(P,PQ'}$iS+W'_(OR.^+XQ+y'|R1_.|R/Q+zQ'Y$SR+O'[T*z'X*{Q%m!nS)^%a%nR-U)_Q)m%lR-`)n%hoOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s-_-`-f/]/s/u/z0]0e0k1g1k1u1x1z3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OX(}%V,x0O1|%pmOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%V%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s,x-_-`-f/]/s/u/z0O0]0e0k1g1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OU'c$[$o-aS+`'d0^Q.e+cR1Q.fQ(Z$lR,[([Q(b$qQ*r&oQ4b4kR4c4lT,_(a,`T,^(a,`!`wOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5OR1f/]%frOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s-_-`-f/]/s/u/z0]0e0k1g1u1x1z3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OR2p1k_)y%s)x-f0e3V3f3kQ){%sR0i-iQ(d$rQ*V%}R-n*WT,d(c,e!awOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5OpvOby#j$b$w$x$z${(a)m,`,n-_-`0]Q%Q!`Q%S!a^5P!_4s4u4w4y4{4}a5Q%l)n4t4v4x4z4|5OQ$z!]Q4y5VR4z5W!`wOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5OR(n$yQ${!]Q4{5VR4|5WX)Q%W)R)V-QR-O)SQ0T,}R2R0UQ)U%WQ,|)RQ-R)VR0W-QR%X!cQ)P%VV/|,x0O1|QyOQ#jbY$cy#j)n-_0]Q)n%lQ-_)mR0]-`!`WOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5Ov!hP!q#c&c'X'p'y'|(P*{+j+t,P,}.p.w.|/O1az#PW!h#W#Y#_$O$m%c%g%v&R&^'P(W(^)k*h+b.m1U2||#W[!x#X%[%x(X(Z(])X+a,Y,[,]-S0S2P2^3T3W3h3p3qQ#Y_S#_a4o$b$Oep!S!^!b!d#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$e%o%s%y&l&n'q'r's(Q(V(n(s)a)x*P*]*p*s+g,T,r,s-d-f/]/s/u/z0e0k1g1k1u1x1z3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4rQ$m!QS%c!j)cS%g!k+|S%v!w%ZS&R#T*^U&^#^&f)jd'P#{$y%V*w,c,x0O0p1i1|S(W$l([Q(^$nQ)k%jQ*h&bQ+b'eQ.m+pQ1U.oR2|1}Q*_&TR-r*_#r`OPaby!_!q#c#j#{$b$w$x$y$z${%V%j%l&c'X'p'y'|(P(a)m)n*w*{+j+t,P,`,c,n,x,}-_-`.p.w.|/O0O0]0p1a1i1|4o4s4t4u4v4w4x4y4z4{4|4}5OY#OW!h#_'P)kT#Z`#OQ0l-lR2Z0lQ&d#aR*j&dQ&i#dR*m&iQ0q-zR2]0qQ$QfR'V$QQ+h'kR.j+hQ!qPU%p!q+j1aQ+j'pR1a/OQ%{!zR*U%{Q&m#gU*o&m0Y4mQ0Y-VR4m4jQ)d%dR-Y)dQ-e)sR0c-eQ.q+rR1W.qQ.w+tR1Z.wQ,P(PR/S,PQ.}+yR1`.}Q*{'XR.T*{Q3T2^S3d3T3hR3h3WQ,`(aR/_,`Q1j/dR2n1jS1h/b/eR2l1hQ0f-gR2X0fQ-j){R0j-jQ,e(cR/h,eQ/l,gR1n/lQ2s1oS3[2s3^R3^2uQ)R%WS,{)R-QR-Q)VQ2O0QR2}2OQ,y)PR0P,ydxOby#j%l)m)n-_-`0]Q$}!_U'm$b4s4tQ(j$wU(k$x4w4xU(p$z4y4zU(q${4{4|S,_(a,`U/r,n4}5OQ5X4uR5Y4v)ltOPW[_abepy!Q!S!^!_!b!d!h!j!k!q!w!x#T#W#X#Y#^#_#c#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$O$]$_$b$e$l$m$n$w$x$y$z${%V%Z%[%c%g%j%l%o%v%x%y&R&^&b&c&f&l&n'P'X'e'p'q'r's'y'|(P(Q(V(W(X(Z([(](^(a(n(s)X)a)c)j)k)m)n*P*]*^*h*p*s*w*{+a+b+g+j+p+t+|,P,T,Y,[,],`,c,n,r,s,x,}-S-_-`-d.m.o.p.w.|/O/]/s/u/z0O0S0]0k0p1U1a1g1i1k1u1x1z1|1}2P2^2|3T3W3h3p3q3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5O_)z%s)x-f0e3V3f3kQ!tTQ$r!UQ$s!WQ$t!XQ%}#QQ&P#SQ(h$uQ(i$vQ*W&OQ*Y3oS/j,g,iQ/n,hQ/o,jQ1m/lS1o/n1qQ2u1rR3Z2r'iSOTabehpy!S!U!W!X!^!_!b!d#Q#S#^#j#k#n#o#p#q#r#s#t#u#v#w#x#|$U$[$]$^$_$b$e$o$u$v$w$x$y$z${%V%l%r%s%y&O&a&n'd'j(V(a(f(n(s)j)m)n)x*P*p*s*x+c+d+g,T,`,c,g,h,i,j,m,n,r,s,x-]-_-`-a-f-i.S.f.h/]/l/n/s/u/z0O0]0^0e0k1g1k1q1r1u1x1z1|2r3V3f3k3o3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OQ)|%sQ-g)xQ0d-fQ2W0eQ3g3VQ3i3fR3m3k!bdOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`/]0]4s4t4u4v4w4x4y4z4{4|4}5OU#fa$e4oS#ye4hS$ap4iQ$p!SQ$|!^Q%T!bQ%Y!dQ&q#kQ&s#nQ&t#oQ&u#pQ&v#qQ&w#rQ&x#sQ&y#tQ&z#uS&{#v4RQ&|#wQ&}#xQ'U#|Q'h$]Y'k$_$y,r/u1x^)v%s)x-f0e3V3f3kU*Q%y*P0kS*q&n4UQ,S(VQ,q(nQ,t(sS-w*p4dQ-x*sQ.i+gQ/V,TQ/b,cQ/w,sQ1t/sQ1y/zQ2j1gQ2o1kQ2w1uQ2z1zQ4V3xQ4W3yQ4X3zQ4Y3{Q4Z3|Q4[3}Q4]4OQ4^4PQ4_4QQ4`4SQ4a4TQ4f4eR4n4r!`VOby!_#j$b$w$x$z${%l(a)m)n,`,n-_-`0]4s4t4u4v4w4x4y4z4{4|4}5O`!gP!q'p+j+t.w/O1aW!}W$O&R'PS#^a4o$O#}ep!S!^!b!d#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$e%s%y&n(V(n(s)x*P*p*s+g,T,r,s-f/]/s/u/z0e0k1g1k1u1x1z3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4rQ$Ti[$k!Q$m$n'e(^+bS%_!i.sS%f!k+|f&Q#T%o&l'q'r's(Q)a*]*^-dQ&a#_Q&b#`S&f#c&cW'O#{*w0p1iQ(l$yW(z%V,x0O1|Q)h%gQ)j%jQ*v'QS*x'X*{S+p'y.pS+{(P,PQ,p(mQ,w)OQ-])kQ.S*yQ.o+qQ/R+}Q/a,cS0Q,}0UQ2{1}R3a2|'h[OPWbeipy!S!^!_!b!d!i!k!q#T#_#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$O$]$_$b$e$w$x$y$z${%V%g%l%o%s%y&R&l&n'P'Q'X'p'q'r's(P(Q(V(a(m(n(s)O)a)k)m)n)x*P*]*^*p*s*w*y*{+g+j+t+|+},P,T,`,c,n,r,s,x-_-`-d-f.s.w/O/]/s/u/z0O0]0e0k0p1a1g1i1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4r4s4t4u4v4w4x4y4z4{4|4}5OQ$l!QQ([$mS(]$n+bQ+a'eQ,](^W0S,}0U1}2|c3pa#`#c%j&c'y+q.p4o(gUOPWabeipy!Q!S!^!_!b!d!i!k!q!w#T#_#`#c#j#k#n#o#p#q#r#s#t#u#v#w#x#{#|$O$]$_$b$e$m$n$w$x$y$z${%V%Z%g%j%l%o%s%v%y&R&c&l&n'P'Q'X'e'p'q'r's'y(P(Q(V(^(a(m(n(s)O)a)k)m)n)x*P*]*^*p*s*w*y*{+b+g+j+q+t+|+},P,T,`,c,n,r,s,x,}-_-`-d-f.p.s.w/O/]/s/u/z0O0U0]0e0k0p1a1g1i1k1u1x1z1|1}2|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OR&U#T%jnObepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%V%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,n,r,s,x-_-`-f/]/s/u/z0O0]0e0k1g1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4r4s4t4u4v4w4x4y4z4{4|4}5OQ#gaQ&T#TQ'R#{W)s%o'r's(QQ*n&lQ+l'qQ-V)aQ-p*]Q-q*^U-{*w0p1iQ/c,cQ0b-dR4j4oQ*[&SR-o*ZU#ba%j4oR&g#c$R_OPW`aby!_!h!q#O#_#c#j#{$b$w$x$y$z${%V%j%l&c'P'X'p'y'|(P(a)k)m)n*w*{+j+t,P,`,c,n,x,}-_-`.p.w.|/O0O0]0p1a1i1|4o4s4t4u4v4w4x4y4z4{4|4}5Ol!yV![!g$T$Z%_%z&]*c*x+{-v.S/RU&[#^&f)jQ*g&bQ,o(lQ,v(zQ.n+pQ/t,pQ/{,wQ1S.oQ2Q0TR3P2RQ*S%yQ-l*PR2Y0kR-m*PT#ea4oQ'T#{Q-z*wQ/d,cQ2[0pR2m1iR-|*w%dkOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%s%y&n(V(a(n(s)m)x*P*p*s+g,T,`,c,n,r,s-_-`-f/]/s/u/z0]0e0k1g1k1u1x1z3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OW({%V,x0O1|T)o%l)n%pjOabepy!S!^!_!b!d#j#k#n#o#p#q#r#s#t#u#v#w#x#|$]$_$b$e$w$x$y$z${%V%l%s%y&n(V(a(n(s)m)n)x*P*p*s+g,T,`,c,n,r,s,x-_-`-f/]/s/u/z0O0]0e0k1g1k1u1x1z1|3V3f3k3x3y3z3{3|3}4O4P4Q4R4S4T4U4d4e4h4i4o4r4s4t4u4v4w4x4y4z4{4|4}5OT'a$[-aQ'l$_Q(o$yQ/v,rQ1v/uR2y1x[!pP!q'p+j/O1aT.u+t.wU!{V![(lQ%]!gU'Z$T$Z,pQ)[%_S.Q*x+{T0v.S/Rd!lP!q'p(P+j+t,P.w/O1aV%`!i+}.sR%e!jW%^!g%_+{/RQ)g%fR-[)hQ)t%oV+m'r's(QR+s'yT.v+t.wR+z'|`!nP!q'p+j+t.w/O1aT%a!i.sR/f,cR/g,cR-h)xR)|%sT/k,g/lQ1p/nR2t1qR2t1r",nodeNames:`⚠ LineComment BlockComment Program ModuleDeclaration MarkerAnnotation Identifier ScopedIdentifier . Annotation ) ( AnnotationArgumentList LambdaExpression Definition FormalParameters ReceiverParameter void PrimitiveType TypeName ScopedTypeName GenericType TypeArguments AnnotatedType Wildcard extends super , ArrayType ] Dimension [ this FormalParameter Modifiers public protected private abstract static final strictfp default synchronized native transient volatile sealed value NonSealed non SpreadParameter VariableDeclarator AssignOp } { ArrayInitializer InferredParameters Block BinaryExpression CompareOp CompareOp CompareOp LogicOp LogicOp BitOp BitOp BitOp ArithOp ArithOp BitOp InstanceofExpression instanceof TypePattern UnnamedPattern _ RecordPattern InferredPattern var TernaryExpression LogicOp : UpdateExpression UpdateOp IntegerLiteral FloatingPointLiteral BooleanLiteral CharacterLiteral StringLiteral TextBlock null ClassLiteral class ParenthesizedExpression ObjectCreationExpression new ArgumentList ClassBody ; FieldDeclaration MethodDeclaration TypeParameters TypeParameter TypeBound Throws throws ClassDeclaration Superclass SuperInterfaces implements InterfaceTypeList Permits permits RecordDeclaration record RecordHeader RecordComponent RecordBody CompactConstructorDeclaration InterfaceDeclaration interface ExtendsInterfaces InterfaceBody ConstantDeclaration EnumDeclaration enum EnumBody EnumConstant EnumBodyDeclarations AnnotationTypeDeclaration @interface AnnotationTypeBody AnnotationTypeElementDeclaration StaticInitializer ConstructorDeclaration ConstructorBody ExplicitConstructorInvocation FieldAccess ArrayAccess MethodInvocation MethodName MethodReference ArrayCreationExpression Dimension UnaryExpression LogicOp BitOp SwitchExpression switch SwitchBlock SwitchRule SwitchLabel case when ExpressionStatement ThrowStatement throw CastExpression AssignmentExpression AssignOp ElementValueArrayInitializer ElementValuePair open module ModuleBody ModuleDirective requires transitive exports to opens uses provides with PackageDeclaration package ImportDeclaration import Asterisk LabeledStatement Label IfStatement if else WhileStatement while ForStatement for ForSpec LocalVariableDeclaration EnhancedForStatement ForSpec AssertStatement assert SwitchStatement DoStatement do BreakStatement break ContinueStatement continue ReturnStatement return SynchronizedStatement TryStatement try CatchClause catch CatchFormalParameter CatchType FinallyClause finally TryWithResourcesStatement ResourceSpecification Resource YieldStatement yield ClassContent`,maxTerm:310,nodeProps:[[`isolate`,-4,1,2,87,88,``],[`group`,-28,4,58,98,106,113,119,124,129,154,155,174,176,179,181,184,186,189,190,192,194,195,197,199,201,203,204,212,215,`Statement`,-26,6,13,32,59,71,79,82,84,85,86,87,88,89,90,91,93,94,137,138,139,141,142,144,147,157,158,`Expression`,-7,17,18,19,20,21,23,28,`Type`],[`openedBy`,10,`(`,54,`{`],[`closedBy`,11,`)`,55,`}`]],propSources:[f6],skippedNodes:[0,1,2],repeatNodeCount:32,tokenData:"#$g_R!_OX%QXY'fYZ)bZ^'f^p%Qpq'fqr*|rs,^st%Qtu2zuv4avw5qwx7Xxy?pyz@^z{@z{|Ap|}CW}!OCt!O!PEa!P!QNZ!Q!R!+P!R![!.k![!]!;T!]!^!<e!^!_!=R!_!`!?Y!`!a!?|!a!b!Aj!b!c!BY!c!}!IU!}#O!Jk#O#P%Q#P#Q!KX#Q#R!Ku#R#S2z#S#T%Q#T#o2z#o#p!Li#p#q!MV#q#r!No#r#s# ]#s#y%Q#y#z'f#z$f%Q$f$g'f$g#BY2z#BY#BZ# y#BZ$IS2z$IS$I_# y$I_$I|2z$I|$JO# y$JO$JT2z$JT$JU# y$JU$KV2z$KV$KW# y$KW&FU2z&FU&FV# y&FV;'S2z;'S;=`4Z<%lO2zS%VV']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QS%qO']SS%tVOY&ZYZ%lZr&Zrs&ys;'S&Z;'S;=`'`<%lO&ZS&^VOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QS&vP;=`<%l%QS&|UOY&ZYZ%lZr&Zs;'S&Z;'S;=`'`<%lO&ZS'cP;=`<%l&Z_'mk']S&fZOX%QXY'fYZ)bZ^'f^p%Qpq'fqr%Qrs%qs#y%Q#y#z'f#z$f%Q$f$g'f$g#BY%Q#BY#BZ'f#BZ$IS%Q$IS$I_'f$I_$I|%Q$I|$JO'f$JO$JT%Q$JT$JU'f$JU$KV%Q$KV$KW'f$KW&FU%Q&FU&FV'f&FV;'S%Q;'S;=`&s<%lO%Q_)iY']S&fZX^*Xpq*X#y#z*X$f$g*X#BY#BZ*X$IS$I_*X$I|$JO*X$JT$JU*X$KV$KW*X&FU&FV*XZ*^Y&fZX^*Xpq*X#y#z*X$f$g*X#BY#BZ*X$IS$I_*X$I|$JO*X$JT$JU*X$KV$KW*X&FU&FV*XV+TX$VP']SOY%QYZ%lZr%Qrs%qs!_%Q!_!`+p!`;'S%Q;'S;=`&s<%lO%QV+wV!^R']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QT,aXOY,|YZ%lZr,|rs1as#O,|#O#P0k#P;'S,|;'S;=`1Z<%lO,|T-PXOY-lYZ%lZr-lrs.^s#O-l#O#P.x#P;'S-l;'S;=`1T<%lO-lT-qX']SOY-lYZ%lZr-lrs.^s#O-l#O#P.x#P;'S-l;'S;=`1T<%lO-lT.cV!zPOY&ZYZ%lZr&Zrs&ys;'S&Z;'S;=`'`<%lO&ZT.}V']SOY-lYZ%lZr-lrs/ds;'S-l;'S;=`1T<%lO-lT/gXOY,|YZ%lZr,|rs0Ss#O,|#O#P0k#P;'S,|;'S;=`1Z<%lO,|T0XU!zPOY&ZYZ%lZr&Zs;'S&Z;'S;=`'`<%lO&ZT0nVOY-lYZ%lZr-lrs/ds;'S-l;'S;=`1T<%lO-lT1WP;=`<%l-lT1^P;=`<%l,|T1fV!zPOY&ZYZ%lZr&Zrs1{s;'S&Z;'S;=`'`<%lO&ZT2QS'ZSXY2^YZ2m]^2rpq2^P2aSXY2^YZ2m]^2rpq2^P2rO'[PP2wP'[PYZ2m_3Rb']S&lZOY%QYZ%lZr%Qrs%qst%Qtu2zu!Q%Q!Q![2z![!c%Q!c!}2z!}#R%Q#R#S2z#S#T%Q#T#o2z#o$g%Q$g;'S2z;'S;=`4Z<%lO2z_4^P;=`<%l2zV4hX']S!gROY%QYZ%lZr%Qrs%qs!_%Q!_!`5T!`;'S%Q;'S;=`&s<%lO%QV5[V$eR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QV5xZ'UR']SOY%QYZ%lZr%Qrs%qsv%Qvw6kw!_%Q!_!`5T!`;'S%Q;'S;=`&s<%lO%QV6rV!aR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QT7^Z']SOY8PYZ%lZr8Prs9_sw8Pwx%Qx#O8P#O#P:i#P;'S8P;'S;=`?j<%lO8PT8UX']SOY%QYZ%lZr%Qrs%qsw%Qwx8qx;'S%Q;'S;=`&s<%lO%QT8xV!yP']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QT9bXOY&ZYZ%lZr&Zrs&ysw&Zwx9}x;'S&Z;'S;=`'`<%lO&ZT:SV!yPOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QT:nZ']SOY;aYZ%lZr;ars<Xsw;awx8Px#O;a#O#P8P#P;'S;a;'S;=`=s<%lO;aT;fZ']SOY;aYZ%lZr;ars<Xsw;awx8qx#O;a#O#P%Q#P;'S;a;'S;=`=s<%lO;aT<[ZOY<}YZ%lZr<}rs=ysw<}wx9}x#O<}#O#P&Z#P;'S<};'S;=`?d<%lO<}T=QZOY;aYZ%lZr;ars<Xsw;awx8qx#O;a#O#P%Q#P;'S;a;'S;=`=s<%lO;aT=vP;=`<%l;aT=|ZOY<}YZ%lZr<}rs>osw<}wx9}x#O<}#O#P&Z#P;'S<};'S;=`?d<%lO<}P>rVOY>oZw>owx?Xx#O>o#P;'S>o;'S;=`?^<%lO>oP?^O!yPP?aP;=`<%l>oT?gP;=`<%l<}T?mP;=`<%l8P_?wVZZ']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QV@eVYR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_ATX$xW']S!gROY%QYZ%lZr%Qrs%qs!_%Q!_!`5T!`;'S%Q;'S;=`&s<%lO%QVAwZ!fR']SOY%QYZ%lZr%Qrs%qs{%Q{|Bj|!_%Q!_!`5T!`;'S%Q;'S;=`&s<%lO%QVBqV!uR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QVC_VkR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_C}[&|W!fR']SOY%QYZ%lZr%Qrs%qs}%Q}!OBj!O!_%Q!_!`5T!`!aDs!a;'S%Q;'S;=`&s<%lO%QVDzV'SR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_EhZWY']SOY%QYZ%lZr%Qrs%qs!O%Q!O!PFZ!P!Q%Q!Q![Gi![;'S%Q;'S;=`&s<%lO%QVF`X']SOY%QYZ%lZr%Qrs%qs!O%Q!O!PF{!P;'S%Q;'S;=`&s<%lO%QVGSV'OR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QTGpc']S!wPOY%QYZ%lZr%Qrs%qs!Q%Q!Q![Gi![!f%Q!f!gH{!g!hIi!h!iH{!i#R%Q#R#SMc#S#W%Q#W#XH{#X#YIi#Y#ZH{#Z;'S%Q;'S;=`&s<%lO%QTISV']S!wPOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QTIn]']SOY%QYZ%lZr%Qrs%qs{%Q{|Jg|}%Q}!OJg!O!Q%Q!Q![KX![;'S%Q;'S;=`&s<%lO%QTJlX']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q![KX![;'S%Q;'S;=`&s<%lO%QTK`c']S!wPOY%QYZ%lZr%Qrs%qs!Q%Q!Q![KX![!f%Q!f!gH{!g!h%Q!h!iH{!i#R%Q#R#SLk#S#W%Q#W#XH{#X#Y%Q#Y#ZH{#Z;'S%Q;'S;=`&s<%lO%QTLpZ']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q![KX![#R%Q#R#SLk#S;'S%Q;'S;=`&s<%lO%QTMhZ']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q![Gi![#R%Q#R#SMc#S;'S%Q;'S;=`&s<%lO%Q_Nb]']S!gROY%QYZ%lZr%Qrs%qsz%Qz{! Z{!P%Q!P!Q!'|!Q!_%Q!_!`5T!`;'S%Q;'S;=`&s<%lO%Q_! `X']SOY! ZYZ! {Zr! Zrs!#hsz! Zz{!$v{;'S! Z;'S;=`!&[<%lO! Z_!!QT']SOz!!az{!!s{;'S!!a;'S;=`!#b<%lO!!aZ!!dTOz!!az{!!s{;'S!!a;'S;=`!#b<%lO!!aZ!!vVOz!!az{!!s{!P!!a!P!Q!#]!Q;'S!!a;'S;=`!#b<%lO!!aZ!#bOQZZ!#eP;=`<%l!!a_!#kXOY!$WYZ! {Zr!$Wrs!&bsz!$Wz{!'Q{;'S!$W;'S;=`!'v<%lO!$W_!$ZXOY! ZYZ! {Zr! Zrs!#hsz! Zz{!$v{;'S! Z;'S;=`!&[<%lO! Z_!${Z']SOY! ZYZ! {Zr! Zrs!#hsz! Zz{!$v{!P! Z!P!Q!%n!Q;'S! Z;'S;=`!&[<%lO! Z_!%uV']SQZOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_!&_P;=`<%l! Z_!&eXOY!$WYZ! {Zr!$Wrs!!asz!$Wz{!'Q{;'S!$W;'S;=`!'v<%lO!$W_!'TZOY! ZYZ! {Zr! Zrs!#hsz! Zz{!$v{!P! Z!P!Q!%n!Q;'S! Z;'S;=`!&[<%lO! Z_!'yP;=`<%l!$W_!(TV']SPZOY!'|YZ%lZr!'|rs!(js;'S!'|;'S;=`!)p<%lO!'|_!(oVPZOY!)UYZ%lZr!)Urs!)vs;'S!)U;'S;=`!*y<%lO!)U_!)ZVPZOY!'|YZ%lZr!'|rs!(js;'S!'|;'S;=`!)p<%lO!'|_!)sP;=`<%l!'|_!){VPZOY!)UYZ%lZr!)Urs!*bs;'S!)U;'S;=`!*y<%lO!)UZ!*gSPZOY!*bZ;'S!*b;'S;=`!*s<%lO!*bZ!*vP;=`<%l!*b_!*|P;=`<%l!)UT!+Wq']S!vPOY%QYZ%lZr%Qrs%qs!O%Q!O!P!-_!P!Q%Q!Q![!.k![!d%Q!d!e!1u!e!f%Q!f!gH{!g!hIi!h!iH{!i!n%Q!n!o!0a!o!z%Q!z!{!3s!{#R%Q#R#S!0}#S#U%Q#U#V!1u#V#W%Q#W#XH{#X#YIi#Y#ZH{#Z#`%Q#`#a!0a#a#l%Q#l#m!3s#m;'S%Q;'S;=`&s<%lO%QT!-fa']S!wPOY%QYZ%lZr%Qrs%qs!Q%Q!Q![Gi![!f%Q!f!gH{!g!hIi!h!iH{!i#W%Q#W#XH{#X#YIi#Y#ZH{#Z;'S%Q;'S;=`&s<%lO%QT!.ri']S!vPOY%QYZ%lZr%Qrs%qs!O%Q!O!P!-_!P!Q%Q!Q![!.k![!f%Q!f!gH{!g!hIi!h!iH{!i!n%Q!n!o!0a!o#R%Q#R#S!0}#S#W%Q#W#XH{#X#YIi#Y#ZH{#Z#`%Q#`#a!0a#a;'S%Q;'S;=`&s<%lO%QT!0hV']S!vPOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QT!1SZ']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q![!.k![#R%Q#R#S!0}#S;'S%Q;'S;=`&s<%lO%QT!1zY']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q!R!2j!R!S!2j!S;'S%Q;'S;=`&s<%lO%QT!2q`']S!vPOY%QYZ%lZr%Qrs%qs!Q%Q!Q!R!2j!R!S!2j!S!n%Q!n!o!0a!o#R%Q#R#S!1u#S#`%Q#`#a!0a#a;'S%Q;'S;=`&s<%lO%QT!3x_']SOY%QYZ%lZr%Qrs%qs!O%Q!O!P!4w!P!Q%Q!Q![!7V![!c%Q!c!i!7V!i#T%Q#T#Z!7V#Z;'S%Q;'S;=`&s<%lO%QT!4|]']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q![!5u![!c%Q!c!i!5u!i#T%Q#T#Z!5u#Z;'S%Q;'S;=`&s<%lO%QT!5zc']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q![!5u![!c%Q!c!i!5u!i!r%Q!r!sIi!s#R%Q#R#S!4w#S#T%Q#T#Z!5u#Z#d%Q#d#eIi#e;'S%Q;'S;=`&s<%lO%QT!7^i']S!vPOY%QYZ%lZr%Qrs%qs!O%Q!O!P!8{!P!Q%Q!Q![!7V![!c%Q!c!i!7V!i!n%Q!n!o!0a!o!r%Q!r!sIi!s#R%Q#R#S!:V#S#T%Q#T#Z!7V#Z#`%Q#`#a!0a#a#d%Q#d#eIi#e;'S%Q;'S;=`&s<%lO%QT!9Qa']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q![!5u![!c%Q!c!i!5u!i!r%Q!r!sIi!s#T%Q#T#Z!5u#Z#d%Q#d#eIi#e;'S%Q;'S;=`&s<%lO%QT!:[]']SOY%QYZ%lZr%Qrs%qs!Q%Q!Q![!7V![!c%Q!c!i!7V!i#T%Q#T#Z!7V#Z;'S%Q;'S;=`&s<%lO%QV!;[X!sR']SOY%QYZ%lZr%Qrs%qs![%Q![!]!;w!];'S%Q;'S;=`&s<%lO%QV!<OV'jR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QV!<lV#UR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_!=YY&uZ']SOY%QYZ%lZr%Qrs%qs!^%Q!^!_!=x!_!`!>l!`;'S%Q;'S;=`&s<%lO%QV!>PX!hR']SOY%QYZ%lZr%Qrs%qs!_%Q!_!`5T!`;'S%Q;'S;=`&s<%lO%QV!>sV!_R']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QV!?aX!VR']SOY%QYZ%lZr%Qrs%qs!_%Q!_!`+p!`;'S%Q;'S;=`&s<%lO%Q_!@TY&tZ']SOY%QYZ%lZr%Qrs%qs!_%Q!_!`!>l!`!a!@s!a;'S%Q;'S;=`&s<%lO%QV!@zY!hR']SOY%QYZ%lZr%Qrs%qs!_%Q!_!`5T!`!a!=x!a;'S%Q;'S;=`&s<%lO%Q_!AsV&xW!rR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_!BaX&jZ']SOY%QYZ%lZr%Qrs%qs#]%Q#]#^!B|#^;'S%Q;'S;=`&s<%lO%QV!CRX']SOY%QYZ%lZr%Qrs%qs#b%Q#b#c!Cn#c;'S%Q;'S;=`&s<%lO%QV!CsX']SOY%QYZ%lZr%Qrs%qs#h%Q#h#i!D`#i;'S%Q;'S;=`&s<%lO%QV!DeX']SOY%QYZ%lZr%Qrs%qs#X%Q#X#Y!EQ#Y;'S%Q;'S;=`&s<%lO%QV!EVX']SOY%QYZ%lZr%Qrs%qs#f%Q#f#g!Er#g;'S%Q;'S;=`&s<%lO%QV!EwX']SOY%QYZ%lZr%Qrs%qs#Y%Q#Y#Z!Fd#Z;'S%Q;'S;=`&s<%lO%QV!FiX']SOY%QYZ%lZr%Qrs%qs#T%Q#T#U!GU#U;'S%Q;'S;=`&s<%lO%QV!GZX']SOY%QYZ%lZr%Qrs%qs#V%Q#V#W!Gv#W;'S%Q;'S;=`&s<%lO%QV!G{X']SOY%QYZ%lZr%Qrs%qs#X%Q#X#Y!Hh#Y;'S%Q;'S;=`&s<%lO%QV!HoV#vR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_!I]b&nZ']SOY%QYZ%lZr%Qrs%qst%Qtu!IUu!Q%Q!Q![!IU![!c%Q!c!}!IU!}#R%Q#R#S!IU#S#T%Q#T#o!IU#o$g%Q$g;'S!IU;'S;=`!Je<%lO!IU_!JhP;=`<%l!IU_!JrVoZ']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QV!K`VmR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QV!K|X!eR']SOY%QYZ%lZr%Qrs%qs!_%Q!_!`5T!`;'S%Q;'S;=`&s<%lO%QV!LpV!XR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_!M`Z'rW!dR']SOY%QYZ%lZr%Qrs%qs!_%Q!_!`5T!`#p%Q#p#q!NR#q;'S%Q;'S;=`&s<%lO%QV!NYV!bR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QV!NvV!WR']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%QT# dV$WP']SOY%QYZ%lZr%Qrs%qs;'S%Q;'S;=`&s<%lO%Q_#!Su']S&fZ&lZOX%QXY'fYZ)bZ^'f^p%Qpq'fqr%Qrs%qst%Qtu2zu!Q%Q!Q![2z![!c%Q!c!}2z!}#R%Q#R#S2z#S#T%Q#T#o2z#o#y%Q#y#z'f#z$f%Q$f$g'f$g#BY2z#BY#BZ# y#BZ$IS2z$IS$I_# y$I_$I|2z$I|$JO# y$JO$JT2z$JT$JU# y$JU$KV2z$KV$KW# y$KW&FU2z&FU&FV# y&FV;'S2z;'S;=`4Z<%lO2z",tokenizers:[0,1,2,3],topRules:{Program:[0,3],ClassContent:[1,217]},dynamicPrecedences:{21:1,74:1,76:1,77:1,259:-1,265:-1},specialized:[{term:258,get:e=>p6[e]||-1}],tokenPrec:10833}),h6=C_.define({name:`java`,parser:m6.configure({props:[m1.add({IfStatement:w1({except:/^\s*({|else\b)/}),TryStatement:w1({except:/^\s*({|catch|finally)\b/}),LabeledStatement:C1,SwitchBlock:e=>{let t=e.textAfter,n=/^\s*\}/.test(t),r=/^\s*(case|default)\b/.test(t);return e.baseIndent+(n?0:r?1:2)*e.unit},Block:function({closing:e,align:t=!0,units:n=1}){return r=>S1(r,t,n,e)}({closing:`}`}),BlockComment:()=>null,Statement:w1({except:/^{/})}),T1.add({"Block SwitchBlock ClassBody ElementValueArrayInitializer ModuleBody EnumBody ConstructorBody RecordBody InterfaceBody ArrayInitializer":function(e){let t=e.firstChild,n=e.lastChild;return t&&t.to<n.from?{from:t.to,to:n.type.isError?e.to:n.from}:null},BlockComment(e){return{from:e.from+2,to:e.to-2}}})]}),languageData:{commentTokens:{line:`//`,block:{open:`/*`,close:`*/`}},indentOnInput:/^\s*(?:case |default:|\{|\})$/}}),g6=e=>/^[ \t]*$/.test(e),_6=(e,t)=>t<=0?0:e.lastIndexOf(`
`,t-1)+1,v6=(e,t)=>{let n=e.indexOf(`
`,t);return n<0?e.length:n};function y6(e,t,n,r){let i=e.substring(_6(e,t),t),a=e.substring(n,v6(e,n));if(!g6(i)||!g6(a))return 0;let o=r.indentUnit;return o&&i.endsWith(o)?o.length:i.endsWith(`	`)?1:Math.min(i.length-i.replace(/ +$/,``).length,o.length)}function b6(e,t,n,r,i){return r===`
`?{from:t,to:n,text:`
`+function(e,t,n){let r=e.substring(_6(e,t),t),i=/^[ \t]*/.exec(r)[0];return r.replace(/[ \t]+$/,``).endsWith(n.blockOpen)?i+n.indentUnit:i}(e,t,i)}:r===`	`?{from:t,to:n,text:i.indentUnit}:r===i.blockClose?{from:t-y6(e,t,n,i),to:n,text:r}:{from:t,to:n,text:r}}var x6={"‘":`'`,"’":`'`,"‚":`'`,"‛":`'`,"“":`"`,"”":`"`,"„":`"`,"‟":`"`,"–":`-`,"—":`--`},S6=/[\u2018-\u201F\u2013\u2014]/g,C6=e=>e.replace(S6,e=>x6[e]??e),w6=G.updateListener.of(e=>{e.docChanged&&e.view.requestMeasure({read:e=>{let t=e.coordsAtPos(e.state.selection.main.head);return t&&t.left-e.scrollDOM.getBoundingClientRect().left+e.scrollDOM.scrollLeft},write:(e,t)=>{e!==null&&e+24<t.scrollDOM.clientWidth&&(t.scrollDOM.scrollLeft=0)}})}),T6=E1.define([{tag:[X.keyword,X.modifier],color:`var(--keyword)`},{tag:[X.typeName,X.standard(X.typeName),X.className],color:`var(--type)`},{tag:[X.number,X.bool,X.null],color:`var(--number)`},{tag:X.string,color:`var(--string)`},{tag:X.character,color:`var(--char)`},{tag:X.comment,color:`var(--comment)`},{tag:[X.operator,X.punctuation],color:`var(--operator)`}]),E6=M.transactionFilter.of(e=>{if(!e.docChanged||e.isUserEvent(`undo`)||e.isUserEvent(`redo`))return e;let t=[];return e.changes.iterChanges((e,n,r,i,a)=>{for(let e of a.toString().matchAll(S6)){let n=r+e.index;t.push({from:n,to:n+1,insert:C6(e[0])})}}),t.length===0?e:[e,{changes:t,sequential:!0}]});function eb(e){let{profile:t,firstLineNumber:n}=e;function r(e,n){let{from:r,to:i}=e.state.selection.main,a=b6(e.state.doc.toString(),r,i,n,t);return e.dispatch({changes:{from:a.from,to:a.to,insert:a.text},selection:O.cursor(a.from+a.text.length),scrollIntoView:!0,userEvent:`input.type`}),!0}let i=new G({state:M.create({doc:e.text,extensions:[ot.highest(Cp.of([{key:`Enter`,run:e=>r(e,`
`)},{key:`Shift-Enter`,run:e=>r(e,`
`)},{key:`Tab`,run:e=>r(e,`	`)}])),G.inputHandler.of((e,n,i,a)=>a===t.blockClose&&r(e,a)),dh({formatNumber:e=>String(e+n-1)}),lv(),pm(),new s1(h6),r0(T6),Cp.of([...m3,...ey]),E6,w6,G.contentAttributes.of({autocorrect:`off`,autocapitalize:`off`,autocomplete:`off`,spellcheck:`false`,"aria-label":`Your code`}),G.updateListener.of(t=>{t.docChanged&&e.onChange(t.state.doc.toString())})]})});return{element:i.dom,getText:()=>i.state.doc.toString(),focus:()=>i.focus(),type(e){i.focus(),e===`
`||e===`	`||e===t.blockClose?r(i,e):i.dispatch(i.state.replaceSelection(e),{scrollIntoView:!0,userEvent:`input.type`})},snippet(e,t){i.focus();let{from:n,to:r}=i.state.selection.main;i.dispatch({changes:{from:n,to:r,insert:e},selection:O.cursor(n+t),scrollIntoView:!0,userEvent:`input.type`})},move(e){i.focus();let t=i.state.selection.main,n=t.empty?Math.max(0,Math.min(i.state.doc.length,t.head+e)):e<0?t.from:t.to;i.dispatch({selection:O.cursor(n),scrollIntoView:!0})},undo(){i.focus(),dv(i)},redo(){i.focus(),fv(i)}}}function tb(e){let{profile:t,firstLineNumber:n}=e,r=l(`div`,{class:`gutter`,"aria-hidden":`true`}),i=l(`textarea`,{class:`plain-area`,autocorrect:`off`,autocapitalize:`off`,autocomplete:`off`,spellcheck:`false`,wrap:`off`,"aria-label":`Your code`});i.value=e.text;let a=l(`div`,{class:`plain-editor`},r,i),o=document.createElement(`canvas`).getContext(`2d`);function s(){if(i.scrollLeft===0)return;let e=getComputedStyle(i);o.font=e.font;let t=i.value.slice(0,i.selectionStart).split(`
`).pop();parseFloat(e.paddingLeft)+o.measureText(t).width+24<i.clientWidth&&(i.scrollLeft=0)}function c(){let t=i.value.split(`
`).length;r.textContent=Array.from({length:t},(e,t)=>String(n+t)).join(`
`),i.rows=t,e.onChange(i.value),requestAnimationFrame(s)}function u(e,t,n){i.focus({preventScroll:!0}),i.setSelectionRange(e,t),(n===``?document.execCommand(`delete`):document.execCommand(`insertText`,!1,n))||(i.setRangeText(n,e,t,`end`),c())}let d=e=>e===`
`||e===`	`||e===t.blockClose;function f(e){let n=b6(i.value,i.selectionStart,i.selectionEnd,e,t);u(n.from,n.to,n.text)}let p=!1,m=e=>{p=!0;try{e()}finally{p=!1}};i.addEventListener(`beforeinput`,e=>{if(p||e.isComposing)return;let n=e.inputType===`insertLineBreak`||e.inputType===`insertParagraph`||e.data===`
`?`
`:e.inputType===`insertText`&&e.data===t.blockClose?t.blockClose:null;n!==null&&(e.preventDefault(),m(()=>f(n)))}),i.addEventListener(`keydown`,e=>{e.key!==`Tab`||e.shiftKey||(e.preventDefault(),m(()=>f(`	`)))});function h(){let e=[...i.value.matchAll(S6)];if(e.length===0)return;let t=C6(i.value.slice(0,i.selectionStart)).length;m(()=>{for(let t of e.reverse())u(t.index,t.index+1,C6(t[0]));i.setSelectionRange(t,t)})}return i.addEventListener(`input`,e=>{let t=e;p||t.isComposing||t.inputType?.startsWith(`history`)||h(),c()}),i.addEventListener(`compositionend`,()=>h()),c(),{element:a,getText:()=>i.value,focus:()=>i.focus({preventScroll:!0}),type(e){m(()=>d(e)?f(e):u(i.selectionStart,i.selectionEnd,e))},snippet(e,t){let n=i.selectionStart;m(()=>u(n,i.selectionEnd,e)),i.setSelectionRange(n+t,n+t)},move(e){i.focus({preventScroll:!0});let{selectionStart:t,selectionEnd:n}=i,r=t===n?Math.max(0,Math.min(i.value.length,t+e)):e<0?t:n;i.setSelectionRange(r,r)},undo(){i.focus({preventScroll:!0}),m(()=>document.execCommand(`undo`))},redo(){i.focus({preventScroll:!0}),m(()=>document.execCommand(`redo`))}}}var nb=[{id:`watch`,title:`Watch`,build:async function(e){let t=await c.watch(u),n=t.source.replace(/\n+$/,``).split(`
`),r=n.reduce((e,t,r)=>(e.push(r===0?0:e[r-1]+n[r-1].length+1),e),[]),i=0,a=l(`div`,{class:`code`}),o=l(`div`,{class:`narration`,"aria-live":`polite`}),s=l(`div`,{class:`note`}),d=l(`div`,{class:`card`}),f=l(`pre`,{class:`output`}),p=l(`span`,{class:`counter`}),m=l(`button`,{class:`button outlined`},`Previous`),h=l(`button`,{class:`button`},`Next`);function g(e,i,a){let o=r[e],s=o+n[e].length,c=e+1>=t.editableFrom&&e+1<t.editableFrom+t.editableCount,u=new Set([o,s]);for(let[,e,n]of t.tokens)n>o&&e<s&&u.add(Math.max(e,o)).add(Math.min(n,s));for(let e of[i,a])e>o&&e<s&&u.add(e);let d=[...u].sort((e,t)=>e-t),f=document.createDocumentFragment();for(let e=0;e+1<d.length;e++){let[n,r]=[d[e],d[e+1]],o=c?t.tokens.find(([,e,t])=>e<=n&&t>=r):void 0,s=[c?``:`dimmed`,o?`t-${o[0].toLowerCase()}`:``,n>=i&&r<=a?`span`:``];f.append(l(`span`,{class:s.join(` `).trim()},t.source.slice(n,r)))}return f}function _(e){return l(`div`,{class:`variable`},`${e.type} ${e.name} = `,l(`span`,{class:e.changed?`value changed`:`value`},e.value))}function v(e,t=0){let n=l(`div`,{class:`scope`},...e[t].map(_));return t+1<e.length&&n.append(v(e,t+1)),n}function y(){let e=t.steps[i],c=(e,i)=>e>n.length?t.source.length:r[e-1]+i-1,[u,y,b,x]=e.span,S=c(u,y),C=c(b,x);a.replaceChildren(...n.map((t,n)=>l(`div`,{class:n+1===e.line?`code-line current`:`code-line`},l(`span`,{class:`number`},String(n+1)),l(`span`,{class:`text`},g(n,S,C))))),o.textContent=e.narration;let ee=t.notes.filter(e=>e.step===i).map(e=>e.text);s.textContent=ee.join(`
`),s.hidden=ee.length===0,d.replaceChildren(l(`h3`,{},e.frame??`Empty call stack`),e.scopes.length>0?v(e.scopes):l(`p`,{class:`quiet`},`No variables yet.`),...e.statics.map(_));let te=t.stdout.slice(0,e.outLen);f.textContent=te||`Nothing printed yet.`,f.classList.toggle(`quiet`,!te),p.textContent=`${i+1} / ${t.steps.length}`,m.disabled=i===0,h.disabled=i===t.steps.length-1}m.onclick=()=>{i=Math.max(0,i-1),y()},h.onclick=()=>{i=Math.min(t.steps.length-1,i+1),y()},e.replaceChildren(l(`p`,{class:`quiet`},`Day ${t.day} · ${t.segmentTitle}`),a,o,s,d,l(`h3`,{class:`label`},`Output`),f,l(`div`,{class:`transport`},m,p,h)),y()}},{id:`write`,title:`Write`,build:async function(e){let t=await c.writeInfo(u),n={plain:tb,codemirror:eb},r=`plain`,i=``,a,o=l(`div`,{class:`editor-slot`}),s=l(`div`,{class:`frame-lines`}),f=l(`div`,{class:`frame-lines`}),p=l(`div`,{class:`editor-frame`},s,o,f);p.style.setProperty(`--indent`,`${t.indent}ch`);let m=l(`div`,{class:`keys`}),h=l(`div`,{class:`keys-home`},m),g=l(`button`,{class:`button`},`Run tests`),_=l(`div`,{class:`results`,"aria-live":`polite`}),v=(e,t)=>e.map((e,n)=>l(`div`,{class:`code-line`},l(`span`,{class:`number`},String(t+n)),l(`span`,{class:`text dimmed`},e)));function y(){f.replaceChildren(...v(t.footer,t.firstLineNumber+i.split(`
`).length))}s.replaceChildren(...v(t.header,t.firstLineNumber-t.header.length));function b(e){r=e,a=n[r]({text:i,profile:t.profile,firstLineNumber:t.firstLineNumber,onChange:e=>{i=e,y()}}),o.replaceChildren(a.element),y()}function x(e,t,n){let r=l(`button`,{class:`key`,type:`button`,...n?{"aria-label":n}:{}},e);return r.addEventListener(`pointerdown`,e=>e.preventDefault()),r.addEventListener(`mousedown`,e=>e.preventDefault()),r.addEventListener(`click`,t),r}m.append(x(`Tab`,()=>a.type(`	`)),...t.profile.snippetKeys.map(e=>x(e.label,()=>a.snippet(e.text,e.cursor),`Insert ${e.text}`)),...t.profile.symbolKeys.map(e=>x(e,()=>a.type(e))),x(`←`,()=>a.move(-1),`Cursor left`),x(`→`,()=>a.move(1),`Cursor right`),x(`Undo`,()=>a.undo()),x(`Redo`,()=>a.redo()));let S=window.visualViewport;function C(){let e=S?window.innerHeight-S.height-S.offsetTop:0,t=p.contains(document.activeElement)&&e>80;m.classList.toggle(`pinned`,t),m.style.bottom=t?`${e}px`:``}S?.addEventListener(`resize`,C),S?.addEventListener(`scroll`,C),p.addEventListener(`focusin`,C),p.addEventListener(`focusout`,()=>setTimeout(C,0));let ee=Object.keys(n).map(e=>{let t=l(`button`,{class:`choice`,type:`button`,"aria-pressed":String(e===r)},e===`plain`?`Plain text`:`CodeMirror`);return t.onclick=()=>{e!==r&&(b(e),ee.forEach(e=>e.setAttribute(`aria-pressed`,String(e===t))))},t}),te=(e,t,n)=>{let r=t.replace(/\n+$/,``),i=l(`pre`,{class:`output`});return r?r.split(`
`).forEach((e,t)=>i.append(l(`div`,t+1===n?{class:`differs`}:{},e||` `))):i.append(l(`span`,{class:`quiet`},`(nothing)`)),l(`div`,{},l(`h4`,{},e),i)};function w(e){let t=e.tests.filter(e=>e.passed).length,n=e.tests.findIndex(e=>!e.passed),r=e.passed?`All tests passed.`:e.tests.length>0?`Tests passed: ${t} of ${e.tests.length}`:`The program could not run.`;_.replaceChildren(l(`h3`,{class:e.passed?`summary passed`:`summary failed`},r),...e.rejected.length>0?e.rejected.map(e=>l(`p`,{class:`diagnostic`},l(`strong`,{},`Line ${e.line} `),e.message,e.hint?` ${e.hint}`:``)):e.headline?[l(`p`,{class:`headline`},e.headline)]:[],...e.why?[l(`p`,{class:`why`},e.why)]:[],...e.tests.map((t,r)=>{let i=t.label===null?t.input:t.input===null?t.label:`${t.label}: ${t.input}`,a=l(`details`,{class:`test`},l(`summary`,{},l(`span`,{class:t.passed?`mark passed`:`mark failed`,"aria-label":t.passed?`passed`:`failed`},t.passed?`✓`:`✗`),i),te(`Expected`,t.expected,r===n?e.diff?.line??0:0),te(`Your output`,t.actual,r===n?e.diff?.line??0:0));return a.open=r===n,a}),l(`p`,{class:`quiet`},`Graded in ${Math.round(e.ms)} ms`))}g.onclick=async()=>{g.disabled=!0,_.replaceChildren(l(`p`,{class:`quiet`},`Running…`));try{w(await c.gradeWrite(u,d,i))}catch(e){_.replaceChildren(l(`p`,{class:`diagnostic`},String(e)))}finally{g.disabled=!1}},e.replaceChildren(l(`p`,{class:`quiet`},`Day ${t.day} · ${t.title}`),l(`div`,{class:`task`},...t.prompt.map(e=>l(`p`,{},e))),l(`h3`,{class:`label`},`Example: ${t.exampleName}. It must print:`),l(`pre`,{class:`output`},t.exampleExpected),l(`div`,{class:`switch`,role:`group`,"aria-label":`Editor`},...ee),p,h,g,_),b(r)}},{id:`check`,title:`Phone check`,build:function(e){let t=l(`button`,{class:`button`},`Phone check`),n=l(`pre`,{class:`output report`}),r=l(`button`,{class:`button outlined`},`Copy`),i=l(`div`,{class:`check-result`},n,r);i.hidden=!0,t.onclick=async()=>{t.disabled=!0,i.hidden=!1,r.disabled=!0;let e=[`JavaVisual web trial: phone check`,`Browser: ${p(navigator.userAgent)}`,navigator.userAgent,``],a=t=>n.textContent=[...e,...t?[t]:[]].join(`
`);a(`Loading the engine…`);try{for(let t of f){a(`${t.name}: loading…`);try{await c.load(t.language),a(`${t.name}: running…`);let n=await c.gradeBug(t.language,t.lesson,t.feedback),r=n.headline===t.headline&&n.step===t.step,i=n.tries>1?` (${n.tries} tries)`:``;e.push(`${t.name}: ${r?`pass`:`FAIL`}, ${Math.round(n.ms)} ms${i}`),r||e.push(`  got: ${n.headline} (step ${n.step})`,`  expected: ${t.headline} (step ${t.step})`)}catch(n){e.push(`${t.name}: FAIL`,`  ${n}`)}a()}}catch(t){e.push(String(t)),a()}t.disabled=!1,r.disabled=!1},r.onclick=async()=>{try{await navigator.clipboard.writeText(n.textContent??``),r.textContent=`Copied`}catch{getSelection()?.selectAllChildren(n),r.textContent=`Selected: copy it from the menu`}setTimeout(()=>r.textContent=`Copy`,2500)},e.replaceChildren(l(`p`,{},`Grades three lessons' buggy code on this phone and times each one.`),t,i)}}],rb=l(`nav`,{class:`tabs`,role:`tablist`}),ib=l(`main`);document.body.append(rb,ib);var ab=nb.map(e=>{let t=l(`section`,{id:e.id},l(`p`,{class:`quiet`},`Loading…`)),n=l(`button`,{class:`tab`,type:`button`,role:`tab`},e.title),r=!1,i=()=>{ab.forEach(e=>{e.section.hidden=e.section!==t,e.tab.setAttribute(`aria-selected`,String(e.tab===n))}),history.replaceState(null,``,`#${e.id}`),r||(r=!0,Promise.resolve(e.build(t)).catch(e=>{r=!1,t.replaceChildren(l(`p`,{class:`diagnostic`},String(e)))}))};return n.onclick=i,rb.append(n),ib.append(t),{section:t,tab:n,open:i,id:e.id}});(ab.find(e=>`#${e.id}`===location.hash)??ab[0]).open();