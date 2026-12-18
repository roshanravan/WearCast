"""Smoke-test the exposed backup and restore screen on a disposable emulator."""
from v163_public_discovery import adb, click, labels, PACKAGE, nodes


def main():
    adb("shell", "am", "start", "-W", "-a", "android.settings.SETTINGS")
    adb("shell", "uiautomator", "dump", "/data/local/tmp/wearcast-backup-health.xml")
    adb("shell", "am", "start", "-W", "-n", PACKAGE + "/.MainActivity")
    click(PACKAGE, "Skip", optional=True)
    click(PACKAGE, "Settings")
    click(PACKAGE, "Backup and restore", scroll=True)
    expected = {"Standard export", "Complete encrypted export", "Import and restore settings", "Open inventory files"}
    assert expected <= set(labels(PACKAGE)), "Backup screen controls unavailable"
    click(PACKAGE, "Complete encrypted export")
    visible = nodes(PACKAGE)
    assert any(n.get("text") == "Protect complete backup" for n in visible)
    assert any(n.get("text") == "Backup password" for n in visible)
    assert any(n.get("text") == "Confirm password" for n in visible)
    choose = next(n for n in visible if n.get("text") == "Choose backup file")
    # The text node may inherit the parent disabled state; verify the fail-closed action by checking no picker opens.
    if choose.get("enabled") == "true":
        from v163_public_discovery import tap
        tap(choose)
        assert "Protect complete backup" in labels(PACKAGE), "Empty password unexpectedly opened the export picker"
    click(PACKAGE, "Cancel")
    click(PACKAGE, "Import and restore settings")
    packages = {n.get("package") for n in nodes()}
    assert any("documentsui" in (package or "") for package in packages), "Android file picker did not open"
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    print("Backup controls, password confirmation gate and Android import picker passed.", flush=True)


if __name__ == "__main__":
    main()
