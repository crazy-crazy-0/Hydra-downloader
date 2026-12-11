"""JSON bridge consumed by app.hydra.engine.python.PythonBridgeImpl.

Every function returns a JSON string; nothing raises across the boundary. yt-dlp is imported
lazily so the interpreter can start before any engine package is installed.
"""

import json
import os
import sys
import threading
import time

from . import BRIDGE_API
from .errors import BridgeError, DownloadCancelled

_handles = {}
_lock = threading.Lock()
_next_handle = 0
_paths = {}


def configure(paths_json):
    """Applies the app-private paths sent by PythonHost right after start (§37)."""
    global _paths
    _paths = json.loads(paths_json)
    for key, env in (
        ("home", "HOME"),
        ("tmp", "TMPDIR"),
        ("cache", "XDG_CACHE_HOME"),
        ("cacert", "SSL_CERT_FILE"),
    ):
        value = _paths.get(key)
        if value:
            os.environ[env] = value
    ytdlp = _paths.get("ytdlpDir")
    if ytdlp and ytdlp not in sys.path:
        sys.path.insert(0, ytdlp)
    site = _paths.get("sitePackages")
    if site and site not in sys.path:
        sys.path.insert(0, site)
    return json.dumps({"ok": True})


def _ok(**kwargs):
    payload = {"ok": True}
    payload.update(kwargs)
    return json.dumps(payload)


def _error(code, message, retryable=True, raw=None):
    return json.dumps(
        {"ok": False, "code": code, "message": message, "retryable": retryable, "raw": raw}
    )


def _import_ytdlp():
    ytdlp = _paths.get("ytdlpDir")
    if ytdlp and ytdlp not in sys.path:
        sys.path.insert(0, ytdlp)
    try:
        import yt_dlp  # noqa: PLC0415 - imported lazily on purpose

        return yt_dlp
    except Exception as exc:  # noqa: BLE001 - surfaced as a coded error
        raise BridgeError(
            code="ENGINE_INCOMPATIBLE",
            message="yt-dlp is not installed. Open the Update Center to install it.",
            retryable=False,
            raw=str(exc),
        )


def version():
    """Reports bridge, Python and yt-dlp versions (§38.1)."""
    ytdlp_version = ""
    extractors = 0
    try:
        yt_dlp = _import_ytdlp()
        ytdlp_version = getattr(yt_dlp.version, "__version__", "unknown")
        extractors = len(yt_dlp.extractor.gen_extractors())
    except BridgeError:
        pass
    return json.dumps(
        {
            "bridge": BRIDGE_API,
            "python": sys.version.split()[0],
            "ytdlp": ytdlp_version,
            "extractors": extractors,
        }
    )


def resolve(request_json):
    """Resolves metadata for a URL without downloading (§38.1)."""
    try:
        request = json.loads(request_json)
        yt_dlp = _import_ytdlp()
        options = {
            "skip_download": True,
            "noplaylist": bool(request.get("flat", False)),
            "quiet": True,
            "no_warnings": True,
            "socket_timeout": 20,
        }
        cache_dir = _paths.get("cache")
        if cache_dir:
            options["cachedir"] = cache_dir
        if request.get("cookiesPath"):
            options["cookiefile"] = request["cookiesPath"]
        if request.get("proxy"):
            options["proxy"] = request["proxy"]
        with yt_dlp.YoutubeDL(options) as ydl:
            info = ydl.extract_info(request["url"], download=False)
            info = ydl.sanitize_info(info)
        return _ok(info=info)
    except BridgeError as exc:
        return _error(exc.code, exc.message, exc.retryable, exc.raw)
    except Exception as exc:  # noqa: BLE001
        return _error("EXTRACTOR_BROKEN", str(exc), True, str(exc))


def start_download(job_json, callback=None):
    """Starts a download on a daemon thread and returns its handle (§38.1)."""
    global _next_handle
    try:
        job = json.loads(job_json)
        _import_ytdlp()
        with _lock:
            _next_handle += 1
            handle = _next_handle
            token = {"cancelled": False, "reason": None}
            _handles[handle] = token
        thread = threading.Thread(
            target=_run_download, args=(handle, token, job, callback), daemon=True
        )
        thread.start()
        return _ok(handle=handle)
    except BridgeError as exc:
        return _error(exc.code, exc.message, exc.retryable, exc.raw)
    except Exception as exc:  # noqa: BLE001
        return _error("PYTHON_ERROR", str(exc), True, str(exc))


def cancel(handle):
    return _signal(handle, "cancel")


def pause(handle):
    return _signal(handle, "pause")


def _signal(handle, reason):
    with _lock:
        token = _handles.get(handle)
    if token is None:
        return _error("UNKNOWN", "Unknown job handle", retryable=False)
    token["cancelled"] = True
    token["reason"] = reason
    return _ok()


def list_extractors():
    try:
        yt_dlp = _import_ytdlp()
        return json.dumps(
            [
                {
                    "name": ie.IE_NAME,
                    "description": (ie.__doc__ or "").strip().split("\n")[0],
                }
                for ie in yt_dlp.extractor.gen_extractors()
            ]
        )
    except BridgeError as exc:
        return json.dumps([{"name": "unavailable", "description": exc.message}])


def self_test():
    """Offline checks only: no sample download (§38.1)."""
    steps = []

    def add(name, fn):
        try:
            steps.append({"name": name, "ok": True, "detail": str(fn())})
        except Exception as exc:  # noqa: BLE001
            steps.append({"name": name, "ok": False, "detail": str(exc)})

    add("interpreter", lambda: sys.version.split()[0])
    add("stdlib ssl", lambda: __import__("ssl").OPENSSL_VERSION)
    add("engines directory", lambda: _paths.get("enginesDir") or "not configured")
    add("yt-dlp import", lambda: _import_ytdlp().version.__version__)
    return json.dumps({"ok": True, "steps": steps})


def _run_download(handle, token, job, callback):
    """Runs one job, reporting rate-limited progress through the Kotlin callback."""
    last_emit = 0.0

    def emit(event):
        nonlocal last_emit
        now = time.monotonic()
        if event.get("t") == "progress" and now - last_emit < 0.25:
            return
        last_emit = now
        if callback is not None:
            try:
                callback.onEvent(json.dumps(event))
            except Exception:  # noqa: BLE001 - never fail a download for a callback error
                pass

    def hook(status):
        if token["cancelled"]:
            raise DownloadCancelled(
                message="Paused" if token["reason"] == "pause" else "Cancelled",
                code="CANCELLED",
            )
        if status.get("status") == "downloading":
            emit(
                {
                    "t": "progress",
                    "bytes": status.get("downloaded_bytes") or 0,
                    "total": status.get("total_bytes") or status.get("total_bytes_estimate"),
                    "speed": status.get("speed"),
                    "eta": status.get("eta"),
                    "filename": status.get("filename"),
                }
            )
        elif status.get("status") == "finished":
            emit({"t": "stage", "name": "post_processing"})

    try:
        yt_dlp = _import_ytdlp()
        options = dict(job.get("options") or {})
        options["progress_hooks"] = [hook]
        options["quiet"] = True
        options["no_warnings"] = True
        with yt_dlp.YoutubeDL(options) as ydl:
            info = ydl.extract_info(job["url"], download=True)
            downloads = (info or {}).get("requested_downloads") or [{}]
            files = [d.get("filepath") for d in downloads if d.get("filepath")]
        emit({"t": "done", "files": files})
    except DownloadCancelled as exc:
        emit({"t": "error", "code": exc.code, "message": exc.message})
    except Exception as exc:  # noqa: BLE001
        emit({"t": "error", "code": "UNKNOWN", "message": str(exc), "raw": str(exc)})
    finally:
        with _lock:
            _handles.pop(handle, None)
