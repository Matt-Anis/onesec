import unittest

from compute_next_version import compute_next_version


class ComputeNextVersionTest(unittest.TestCase):
    def test_feat_pr_title_bumps_minor(self) -> None:
        res = compute_next_version("0.1.0", pr_title="feat(guard): add 30s cooldown")
        self.assertEqual(res.bump, "minor")
        self.assertEqual(res.next_version, "0.2.0")
        self.assertEqual(res.next_version_code, 200)

    def test_fix_pr_title_bumps_patch(self) -> None:
        res = compute_next_version("v0.2.3", pr_title="fix(service): export unlock receiver")
        self.assertEqual(res.bump, "patch")
        self.assertEqual(res.next_version, "0.2.4")
        self.assertEqual(res.next_version_code, 204)

    def test_breaking_bang_bumps_major(self) -> None:
        res = compute_next_version("0.4.2", pr_title="feat(db)!: replace legacy schema")
        self.assertEqual(res.bump, "major")
        self.assertEqual(res.next_version, "1.0.0")
        self.assertEqual(res.next_version_code, 10_000)

    def test_breaking_change_in_body_bumps_major(self) -> None:
        res = compute_next_version(
            "1.2.3",
            pr_title="refactor(core): rewrite state machine",
            pr_body="Summary\n\nBREAKING CHANGE: resets stored cooldown keys",
        )
        self.assertEqual(res.bump, "major")
        self.assertEqual(res.next_version, "2.0.0")
        self.assertEqual(res.next_version_code, 20_000)

    def test_docs_and_chore_skip_release_by_default(self) -> None:
        docs = compute_next_version("0.2.0", pr_title="docs(readme): add screenshots")
        self.assertEqual(docs.bump, "none")
        self.assertEqual(docs.next_version, "0.2.0")

        chore = compute_next_version("0.2.0", pr_title="chore(ci): tune gradle cache")
        self.assertEqual(chore.bump, "none")

    def test_pr_labels_override_title(self) -> None:
        forced_minor = compute_next_version(
            "0.2.0",
            pr_title="chore(release): prepare beta",
            pr_labels=["minor"],
        )
        self.assertEqual(forced_minor.bump, "minor")
        self.assertEqual(forced_minor.next_version, "0.3.0")

        skipped = compute_next_version(
            "0.2.0",
            pr_title="feat(ui): experimental screen",
            pr_labels=["no-release"],
        )
        self.assertEqual(skipped.bump, "none")

    def test_force_bump_for_manual_dispatch(self) -> None:
        res = compute_next_version("0.1.0", force_bump="patch")
        self.assertEqual(res.bump, "patch")
        self.assertEqual(res.next_version, "0.1.1")
        self.assertEqual(res.next_version_code, 101)


if __name__ == "__main__":
    unittest.main()
