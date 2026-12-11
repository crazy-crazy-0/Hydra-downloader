"""Error types shared by the bridge entry points."""


class BridgeError(Exception):
    """An error with a stable code that Kotlin maps to an ErrorCode (§62)."""

    def __init__(self, code, message, retryable=True, raw=None):
        super().__init__(message)
        self.code = code
        self.message = message
        self.retryable = retryable
        self.raw = raw


class DownloadCancelled(BridgeError):
    """Raised by the progress hook when a job is cancelled or paused (§38.3)."""

    def __init__(self, message="Cancelled", code="CANCELLED"):
        super().__init__(code=code, message=message, retryable=False)
