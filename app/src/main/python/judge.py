import io
import json
import math
import sys
import time
import traceback
from typing import Any, Dict, List, Optional, Set, Tuple

MAX_STDOUT_BYTES = 64 * 1024


class _CappedStringIO(io.StringIO):
    def __init__(self, max_bytes: int = MAX_STDOUT_BYTES):
        super().__init__()
        self._max_bytes = max_bytes
        self._written_bytes = 0
        self.truncated = False

    def write(self, s: str) -> int:
        if not s:
            return 0
        encoded = s.encode("utf-8", errors="replace")
        remaining = self._max_bytes - self._written_bytes
        if remaining <= 0:
            self.truncated = True
            return len(s)
        if len(encoded) <= remaining:
            self._written_bytes += len(encoded)
            return super().write(s)
        else:
            clipped = encoded[:remaining].decode("utf-8", errors="ignore")
            self._written_bytes = self._max_bytes
            self.truncated = True
            super().write(clipped)
            return len(s)


def _normalize_tuples(val: Any) -> Any:
    if isinstance(val, tuple):
        return [_normalize_tuples(x) for x in val]
    if isinstance(val, list):
        return [_normalize_tuples(x) for x in val]
    if isinstance(val, dict):
        return {k: _normalize_tuples(v) for k, v in val.items()}
    return val


def _parse_expected(expected_stdout: str) -> Tuple[bool, Any]:
    trimmed = expected_stdout.strip()
    if trimmed == "":
        return False, ""
    if trimmed in ("Infinity", "inf", "+inf", "+Infinity"):
        return True, float("inf")
    if trimmed in ("-Infinity", "-inf"):
        return True, float("-inf")
    try:
        parsed = json.loads(trimmed)
        return True, _normalize_tuples(parsed)
    except Exception:
        return False, trimmed


def _is_bool_like(val: Any) -> bool:
    if isinstance(val, bool):
        return True
    if isinstance(val, int) and not isinstance(val, bool) and val in (0, 1):
        return True
    if isinstance(val, str) and val.strip().lower() in ("true", "false", "1", "0"):
        return True
    return False


def _to_bool(val: Any) -> bool:
    if isinstance(val, bool):
        return val
    if isinstance(val, int):
        return val == 1
    if isinstance(val, str):
        return val.strip().lower() in ("true", "1")
    return bool(val)


def _values_equal(actual: Any, expected: Any, expected_parsed: bool) -> bool:
    actual_norm = _normalize_tuples(actual)

    if not expected_parsed:
        # expected is a trimmed string
        expected_str = str(expected).strip()
        if actual_norm is None:
            return expected_str == "" or expected_str.lower() == "none"
        if isinstance(actual_norm, bool):
            if expected_str.lower() in ("true", "false", "1", "0"):
                return actual_norm == _to_bool(expected_str)
        return str(actual_norm).strip() == expected_str

    # Handle bool vs 1/0/"true"/"false" when expected is boolean-like
    if isinstance(expected, bool) or (isinstance(actual_norm, bool) and _is_bool_like(expected)):
        if _is_bool_like(actual_norm) and _is_bool_like(expected):
            return _to_bool(actual_norm) == _to_bool(expected)
        return False

    # Handle float comparison with 1e-6 tolerance (including int vs float)
    if isinstance(actual_norm, (int, float)) and not isinstance(actual_norm, bool) and \
       isinstance(expected, (int, float)) and not isinstance(expected, bool):
        if math.isinf(actual_norm) or math.isinf(expected):
            return actual_norm == expected
        if math.isnan(actual_norm) and math.isnan(expected):
            return True
        return abs(float(actual_norm) - float(expected)) <= 1e-6

    # Handle infinity string returned as "Infinity" vs float('inf')
    if isinstance(expected, float) and math.isinf(expected) and isinstance(actual_norm, str):
        if expected > 0 and actual_norm.strip() in ("Infinity", "inf", "+inf", "+Infinity"):
            return True
        if expected < 0 and actual_norm.strip() in ("-Infinity", "-inf"):
            return True

    # Handle lists (order matters)
    if isinstance(actual_norm, list) and isinstance(expected, list):
        if len(actual_norm) != len(expected):
            return False
        return all(_values_equal(a, e, True) for a, e in zip(actual_norm, expected))

    # Handle dicts
    if isinstance(actual_norm, dict) and isinstance(expected, dict):
        if set(actual_norm.keys()) != set(expected.keys()):
            return False
        return all(_values_equal(actual_norm[k], expected[k], True) for k in expected)

    if type(actual_norm) is type(expected):
        return actual_norm == expected

    # Fallback trimmed text comparison
    return str(actual_norm).strip() == str(expected).strip()


def _format_actual(val: Any) -> str:
    norm = _normalize_tuples(val)
    if isinstance(norm, float) and math.isinf(norm):
        return "Infinity" if norm > 0 else "-Infinity"
    try:
        return json.dumps(norm)
    except Exception:
        return str(norm)


def _fresh_namespace() -> Dict[str, Any]:
    import bisect
    import collections
    import functools
    import heapq
    import itertools

    return {
        "__builtins__": __builtins__,
        "Any": Any,
        "Dict": Dict,
        "List": List,
        "Optional": Optional,
        "Set": Set,
        "Tuple": Tuple,
        "collections": collections,
        "defaultdict": collections.defaultdict,
        "Counter": collections.Counter,
        "deque": collections.deque,
        "math": math,
        "heapq": heapq,
        "bisect": bisect,
        "itertools": itertools,
        "functools": functools,
        "lru_cache": functools.lru_cache,
    }


def _resolve_method(instance: Any):
    solve_fn = getattr(instance, "solve", None)
    if callable(solve_fn):
        return solve_fn
    for attr_name in dir(instance):
        if attr_name.startswith("_"):
            continue
        attr = getattr(instance, attr_name, None)
        if callable(attr):
            return attr
    return None


def _run_solution_mode(request: Dict[str, Any], on_case_started=None) -> Dict[str, Any]:
    code = request.get("code", "")
    cases = request.get("cases", [])
    is_custom = bool(request.get("isCustom", False))

    namespace = _fresh_namespace()
    try:
        compiled = compile(code, "<solution>", "exec")
        exec(compiled, namespace)
    except SyntaxError as exc:
        err_msg = "".join(traceback.format_exception_only(type(exc), exc)).strip()
        return {
            "verdict": "CE",
            "passed": 0,
            "total": len(cases),
            "runtimeMs": 0,
            "error": err_msg,
            "results": [],
        }
    except Exception as exc:
        err_msg = traceback.format_exc().strip()
        return {
            "verdict": "RE",
            "passed": 0,
            "total": len(cases),
            "runtimeMs": 0,
            "error": err_msg,
            "results": [],
        }

    solution_cls = namespace.get("Solution")
    if solution_cls is None or not callable(solution_cls):
        return {
            "verdict": "CE",
            "passed": 0,
            "total": len(cases),
            "runtimeMs": 0,
            "error": "Class 'Solution' not found in submission.",
            "results": [],
        }

    total = len(cases)
    passed = 0
    results = []
    overall_verdict = "AC" if not is_custom else "RUN"
    total_start = time.perf_counter()

    for idx, case in enumerate(cases):
        if on_case_started is not None:
            if hasattr(on_case_started, "onCaseStarted"):
                on_case_started.onCaseStarted(idx, total)
            else:
                on_case_started(idx, total)

        stdin_str = case.get("stdin", "")
        expected_stdout = case.get("expectedStdout", "")
        hidden = bool(case.get("hidden", False))

        stdout_buf = _CappedStringIO(MAX_STDOUT_BYTES)
        old_stdout = sys.stdout
        case_start = time.perf_counter()
        try:
            args = json.loads(stdin_str) if stdin_str.strip() else {}
            if not isinstance(args, dict):
                raise ValueError("Input JSON must be an object mapping parameter names to values.")

            sys.stdout = stdout_buf
            instance = solution_cls()
            method = _resolve_method(instance)
            if method is None:
                raise AttributeError("No callable method found on class Solution.")
            actual_val = method(**args)
            case_ms = int((time.perf_counter() - case_start) * 1000)
            captured_stdout = stdout_buf.getvalue()
            if stdout_buf.truncated:
                captured_stdout += "\n...[stdout truncated at 64 KB]"

            actual_formatted = _format_actual(actual_val)
            if is_custom:
                results.append({
                    "index": idx,
                    "hidden": hidden,
                    "passed": True,
                    "verdict": "RUN",
                    "actualOutput": actual_formatted,
                    "expectedOutput": "",
                    "stdout": captured_stdout,
                    "error": "",
                    "runtimeMs": case_ms,
                })
            else:
                expected_parsed, expected_val = _parse_expected(expected_stdout)
                ok = _values_equal(actual_val, expected_val, expected_parsed)
                if ok:
                    passed += 1
                    case_verdict = "AC"
                else:
                    case_verdict = "WA"
                    if overall_verdict == "AC":
                        overall_verdict = "WA"
                results.append({
                    "index": idx,
                    "hidden": hidden,
                    "passed": ok,
                    "verdict": case_verdict,
                    "actualOutput": actual_formatted,
                    "expectedOutput": expected_stdout,
                    "stdout": captured_stdout,
                    "error": "",
                    "runtimeMs": case_ms,
                })
        except Exception:
            case_ms = int((time.perf_counter() - case_start) * 1000)
            captured_stdout = stdout_buf.getvalue()
            err_msg = traceback.format_exc().strip()
            if overall_verdict in ("AC", "RUN"):
                overall_verdict = "RE"
            results.append({
                "index": idx,
                "hidden": hidden,
                "passed": False,
                "verdict": "RE",
                "actualOutput": "",
                "expectedOutput": "" if is_custom else expected_stdout,
                "stdout": captured_stdout,
                "error": err_msg,
                "runtimeMs": case_ms,
            })
        finally:
            sys.stdout = old_stdout

    total_ms = int((time.perf_counter() - total_start) * 1000)
    return {
        "verdict": overall_verdict,
        "passed": passed,
        "total": total,
        "runtimeMs": total_ms,
        "error": "",
        "results": results,
    }


def _run_script_mode(request: Dict[str, Any], on_case_started=None) -> Dict[str, Any]:
    code = request.get("code", "")
    cases = request.get("cases", [])

    try:
        compiled = compile(code, "<reference_script>", "exec")
    except SyntaxError as exc:
        err_msg = "".join(traceback.format_exception_only(type(exc), exc)).strip()
        return {
            "verdict": "CE",
            "passed": 0,
            "total": len(cases),
            "runtimeMs": 0,
            "error": err_msg,
            "results": [],
        }

    total = len(cases)
    passed = 0
    results = []
    overall_verdict = "AC"
    total_start = time.perf_counter()

    for idx, case in enumerate(cases):
        if on_case_started is not None:
            if hasattr(on_case_started, "onCaseStarted"):
                on_case_started.onCaseStarted(idx, total)
            else:
                on_case_started(idx, total)

        stdin_str = case.get("stdin", "")
        expected_stdout = case.get("expectedStdout", "")
        hidden = bool(case.get("hidden", False))

        stdout_buf = _CappedStringIO(MAX_STDOUT_BYTES)
        stdin_buf = io.StringIO(stdin_str + "\n")
        old_stdout = sys.stdout
        old_stdin = sys.stdin
        case_start = time.perf_counter()
        try:
            namespace = _fresh_namespace()
            namespace["__name__"] = "__main__"
            sys.stdout = stdout_buf
            sys.stdin = stdin_buf
            exec(compiled, namespace)
            case_ms = int((time.perf_counter() - case_start) * 1000)
            captured_stdout = stdout_buf.getvalue().strip()
            expected_parsed, expected_val = _parse_expected(expected_stdout)

            # Parse captured stdout as JSON if possible for numeric/boolean/list equivalence
            actual_parsed: Any = captured_stdout
            try:
                actual_parsed = json.loads(captured_stdout)
            except Exception:
                pass

            ok = _values_equal(actual_parsed, expected_val, expected_parsed)
            if ok:
                passed += 1
                case_verdict = "AC"
            else:
                case_verdict = "WA"
                if overall_verdict == "AC":
                    overall_verdict = "WA"
            results.append({
                "index": idx,
                "hidden": hidden,
                "passed": ok,
                "verdict": case_verdict,
                "actualOutput": captured_stdout,
                "expectedOutput": expected_stdout,
                "stdout": captured_stdout,
                "error": "",
                "runtimeMs": case_ms,
            })
        except Exception:
            case_ms = int((time.perf_counter() - case_start) * 1000)
            err_msg = traceback.format_exc().strip()
            if overall_verdict == "AC":
                overall_verdict = "RE"
            results.append({
                "index": idx,
                "hidden": hidden,
                "passed": False,
                "verdict": "RE",
                "actualOutput": "",
                "expectedOutput": expected_stdout,
                "stdout": stdout_buf.getvalue(),
                "error": err_msg,
                "runtimeMs": case_ms,
            })
        finally:
            sys.stdout = old_stdout
            sys.stdin = old_stdin

    total_ms = int((time.perf_counter() - total_start) * 1000)
    return {
        "verdict": overall_verdict,
        "passed": passed,
        "total": total,
        "runtimeMs": total_ms,
        "error": "",
        "results": results,
    }


def execute_judge(request_json: str, on_case_started=None) -> str:
    request = json.loads(request_json)
    mode = request.get("mode", "solution")
    if mode == "script":
        response = _run_script_mode(request, on_case_started=on_case_started)
    else:
        response = _run_solution_mode(request, on_case_started=on_case_started)
    return json.dumps(response)
