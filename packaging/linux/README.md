# Archive for Linux x86-64

What makes the ready-to-install archive: the plugin, the native Libadalang
libraries and AdaLang Analyzer, with an installer and a self-test.

- `make-archive.sh` assembles it, once Maven has packaged the plugin.
- `files` is what goes in it beside those three; `selftest` is the Java part of
  its self-test.
- `test` is for [`linux-archive.yml`](../../.github/workflows/linux-archive.yml),
  which builds the archive, installs it on each supported distribution, and
  scans a project with it against a SonarQube server.
