const CPP_STARTER = `#include <bits/stdc++.h>
using namespace std;

int main() {
    // \u5173\u95ED C \u4E0E C++ \u6807\u51C6\u6D41\u7684\u540C\u6B65\uFF0C\u52A0\u5FEB\u5927\u91CF\u8F93\u5165\u65F6\u7684\u8BFB\u53D6\u901F\u5EA6
    ios::sync_with_stdio(false);
    cin.tie(nullptr);

    // TODO: \u5728\u6B64\u8BFB\u53D6\u8F93\u5165\u5E76\u8F93\u51FA\u7B54\u6848
    // \u4F8B\u5982\uFF1Aint n; cin >> n;

    return 0;
}
`;
const JAVA_STARTER = `import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.StringTokenizer;

public class Main {
    public static void main(String[] args) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        StringBuilder out = new StringBuilder();

        // TODO: \u5728\u6B64\u8BFB\u53D6\u8F93\u5165\u5E76\u8F93\u51FA\u7B54\u6848
        // \u4F8B\u5982\uFF1AStringTokenizer st = new StringTokenizer(in.readLine());

        System.out.print(out);
    }
}
`;
const PYTHON_STARTER = `import sys


def solve() -> None:
    data = sys.stdin.buffer.read().split()

    # TODO: \u5728\u6B64\u8BFB\u53D6\u8F93\u5165\u5E76\u8F93\u51FA\u7B54\u6848
    # \u4F8B\u5982\uFF1An = int(data[0])


if __name__ == "__main__":
    solve()
`;
const JAVASCRIPT_STARTER = `const fs = require('fs')

const data = fs.readFileSync(0, 'utf8').trim().split(/\\s+/)

function solve() {
  // TODO: \u5728\u6B64\u8BFB\u53D6\u8F93\u5165\u5E76\u8F93\u51FA\u7B54\u6848
  // \u4F8B\u5982\uFF1Aconst n = Number(data[0])
}

solve()
`;
const GO_STARTER = `package main

import (
	"bufio"
	"os"
)

// \u9700\u8981 fmt \u65F6\u5728 import \u4E2D\u8FFD\u52A0 "fmt"\uFF0C\u5426\u5219 Go \u4F1A\u56E0\u672A\u4F7F\u7528\u7684\u5BFC\u5165\u800C\u7F16\u8BD1\u5931\u8D25\u3002
func solve(in *bufio.Reader, out *bufio.Writer) {
	// TODO: \u5728\u6B64\u8BFB\u53D6\u8F93\u5165\u5E76\u8F93\u51FA\u7B54\u6848
	// \u4F8B\u5982\uFF1Avar n int; fmt.Fscan(in, &n); fmt.Fprintln(out, n)
}

func main() {
	in := bufio.NewReader(os.Stdin)
	out := bufio.NewWriter(os.Stdout)
	defer out.Flush()

	solve(in, out)
}
`;
const RUST_STARTER = `use std::io::{self, Read};

fn main() {
    let mut input = String::new();
    io::stdin().read_to_string(&mut input).expect("read stdin");
    let tokens: Vec<&str> = input.split_whitespace().collect();

    // TODO: \u5728\u6B64\u5904\u7406 tokens \u5E76\u8F93\u51FA\u7B54\u6848
    // \u4F8B\u5982\uFF1Alet n: usize = tokens[0].parse().unwrap();
    //      println!("{}", n);
}
`;
const LANGUAGE_RUNTIMES = {
  cpp: {
    runtime: "C++17 \xB7 GCC 9",
    submitHint: "\u5355\u6587\u4EF6\u63D0\u4EA4\uFF0C\u53EF\u76F4\u63A5\u4F7F\u7528 bits/stdc++.h \u4E0E STL\uFF1B\u4E0D\u8981\u989D\u5916\u63D0\u4EA4\u5934\u6587\u4EF6\u3002",
    indentSize: 4,
    starter: CPP_STARTER
  },
  java: {
    runtime: "Java 13 \xB7 OpenJDK",
    submitHint: "\u4E3B\u7C7B\u540D\u5FC5\u987B\u662F Main\uFF0C\u4E14\u4E0D\u80FD\u5199\u5728 package \u91CC\uFF1B\u63D0\u4EA4\u5355\u4E2A .java \u6587\u4EF6\u5185\u5BB9\u3002",
    indentSize: 4,
    starter: JAVA_STARTER
  },
  python: {
    runtime: "Python 3.8",
    submitHint: "\u5355\u6587\u4EF6\u63D0\u4EA4\uFF0C\u4F7F\u7528 sys.stdin \u8BFB\u53D6\u8F93\u5165\uFF1B\u4E0D\u8981\u5728\u9876\u5C42\u5199 input() \u4F9D\u8D56\u4EA4\u4E92\u3002",
    indentSize: 4,
    starter: PYTHON_STARTER
  },
  javascript: {
    runtime: "Node.js 12",
    submitHint: "\u5355\u6587\u4EF6\u63D0\u4EA4\uFF0C\u4F7F\u7528 CommonJS\uFF08require\uFF09\uFF0C\u4E0D\u8981\u4F7F\u7528 ESM import\u3002",
    indentSize: 2,
    starter: JAVASCRIPT_STARTER
  },
  go: {
    runtime: "Go 1.13",
    submitHint: "\u5FC5\u987B\u662F package main \u4E14\u5305\u542B main()\uFF0C\u672A\u4F7F\u7528\u7684 import \u4F1A\u5BFC\u81F4\u7F16\u8BD1\u5931\u8D25\u3002",
    indentSize: 4,
    starter: GO_STARTER
  },
  rust: {
    runtime: "Rust 1.40",
    submitHint: "\u5355\u6587\u4EF6\u63D0\u4EA4\uFF08crate \u6839\uFF09\uFF0C\u4ECE\u6807\u51C6\u8F93\u5165\u8BFB\u53D6\u5168\u90E8\u6570\u636E\u540E\u81EA\u884C\u89E3\u6790\u3002",
    indentSize: 4,
    starter: RUST_STARTER
  }
};
function starterCode(language) {
  return LANGUAGE_RUNTIMES[language]?.starter ?? "";
}
function languageRuntime(language) {
  return LANGUAGE_RUNTIMES[language] ?? null;
}
const FUNCTION_TYPES = {
  cpp: {
    int: "int",
    long: "long long",
    bool: "bool",
    string: "string",
    "int[]": "vector<int>",
    "long[]": "vector<long long>",
    "string[]": "vector<string>",
    "int[][]": "vector<vector<int>>"
  },
  java: {
    int: "int",
    long: "long",
    bool: "boolean",
    string: "String",
    "int[]": "int[]",
    "long[]": "long[]",
    "string[]": "String[]",
    "int[][]": "int[][]"
  },
  python: {
    int: "",
    long: "",
    bool: "",
    string: "",
    "int[]": "",
    "long[]": "",
    "string[]": "",
    "int[][]": ""
  },
  javascript: {
    int: "",
    long: "",
    bool: "",
    string: "",
    "int[]": "",
    "long[]": "",
    "string[]": "",
    "int[][]": ""
  },
  go: {
    int: "int",
    long: "int64",
    bool: "bool",
    string: "string",
    "int[]": "[]int",
    "long[]": "[]int64",
    "string[]": "[]string",
    "int[][]": "[][]int"
  },
  rust: {
    int: "i32",
    long: "i64",
    bool: "bool",
    string: "String",
    "int[]": "Vec<i32>",
    "long[]": "Vec<i64>",
    "string[]": "Vec<String>",
    "int[][]": "Vec<Vec<i32>>"
  }
};
function asType(value) {
  return value in FUNCTION_TYPES.cpp ? value : "int";
}
function functionStarter(language, signature) {
  const name = signature.functionName?.trim() || "solve";
  const params = (signature.parameterTypes ?? []).map(asType);
  const returns = asType(signature.returnType ?? "int");
  const types = FUNCTION_TYPES[language];
  const typedParams = (formatter) => params.map((type, index) => formatter(types[type], index)).join(", ");
  switch (language) {
    case "cpp":
      return [
        "class Solution {",
        "public:",
        `    ${types[returns]} ${name}(${typedParams((type, index) => `${type} arg${index}`)}) {`,
        "        // \u5728\u6B64\u5B9E\u73B0\uFF0C\u8FD4\u56DE\u7ED3\u679C\u5373\u53EF\uFF0C\u4E0D\u9700\u8981\u5199 main",
        "    }",
        "};",
        ""
      ].join("\n");
    case "java":
      return [
        "class Solution {",
        `    public ${types[returns]} ${name}(${typedParams((type, index) => `${type} arg${index}`)}) {`,
        "        // \u5728\u6B64\u5B9E\u73B0\uFF0C\u8FD4\u56DE\u7ED3\u679C\u5373\u53EF\uFF0C\u4E0D\u9700\u8981\u5199 main",
        "    }",
        "}",
        ""
      ].join("\n");
    case "python":
      return [
        "class Solution:",
        `    def ${name}(self${params.map((_, index) => `, arg${index}`).join("")}):`,
        "        # \u5728\u6B64\u5B9E\u73B0\uFF0C\u8FD4\u56DE\u7ED3\u679C\u5373\u53EF",
        "        pass",
        ""
      ].join("\n");
    case "javascript":
      return [
        "class Solution {",
        `  ${name}(${params.map((_, index) => `arg${index}`).join(", ")}) {`,
        "    // \u5728\u6B64\u5B9E\u73B0\uFF0C\u8FD4\u56DE\u7ED3\u679C\u5373\u53EF",
        "  }",
        "}",
        ""
      ].join("\n");
    case "go":
      return [
        "// \u53EA\u5199\u51FD\u6570\u5373\u53EF\uFF1Apackage \u4E0E main \u7531\u5224\u9898\u7CFB\u7EDF\u8865\u5145",
        `func ${name}(${typedParams((type, index) => `arg${index} ${type}`)}) ${types[returns]} {`,
        "	// \u5728\u6B64\u5B9E\u73B0",
        "}",
        ""
      ].join("\n");
    case "rust":
      return [
        "struct Solution;",
        "",
        "impl Solution {",
        `    pub fn ${name}(${typedParams((type, index) => `arg${index}: ${type}`)}) -> ${types[returns]} {`,
        "        // \u5728\u6B64\u5B9E\u73B0",
        "    }",
        "}",
        ""
      ].join("\n");
    default:
      return "";
  }
}
function starterForProblem(language, problem) {
  if (problem.judgeMode === "FUNCTION") {
    return functionStarter(language, {
      functionName: problem.functionName ?? null,
      parameterTypes: problem.parameterTypes ?? null,
      returnType: problem.returnType ?? null
    });
  }
  return starterCode(language);
}
export {
  LANGUAGE_RUNTIMES,
  functionStarter,
  languageRuntime,
  starterCode,
  starterForProblem
};
