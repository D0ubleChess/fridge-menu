"""在临时目录中核对备份与恢复保护，不连接实际数据库。"""
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

from scripts import data


class BackupTests(unittest.TestCase):
    def setUp(self):
        work = TemporaryDirectory()
        self.addCleanup(work.cleanup)
        self.root = Path(work.name)
        self.covers = self.root / "covers"
        self.covers.mkdir()
        self.backup = self.root / "menu"
        self.image = "82d4f803-19e7-4c6b-80f0-72f989a23a5c.jpg"
        (self.covers / self.image).write_bytes(b"cover")
        for name, value in [("settings", ("test-volume", self.covers)),
                            ("dump", b"SELECT 1;\n"), ("uploads", [self.image])]:
            mock = patch.object(data, name, return_value=value)
            self.addCleanup(mock.stop)
            mock.start()

    def test_snapshot_only_includes_referenced_images(self):
        (self.covers / "unused.png").write_bytes(b"old")
        data.backup(self.backup)
        self.assertEqual(list((self.backup / "covers").iterdir()), [self.backup / "covers" / self.image])
        self.assertEqual(data.verify(self.backup)["covers"][self.image], data.digest(self.covers / self.image))
        with self.assertRaisesRegex(ValueError, "备份目录已存在"):
            data.backup(self.backup)

    def test_changes_during_backup_leave_no_partial_snapshot(self):
        with patch.object(data, "dump", side_effect=[b"before", b"after"]):
            with self.assertRaisesRegex(ValueError, "发生变化"):
                data.backup(self.backup)
        self.assertFalse(self.backup.exists())

    def test_damaged_backup_rejected_before_contacting_docker(self):
        data.backup(self.backup)
        with patch.object(data, "output") as docker:
            (self.backup / "covers" / self.image).unlink()
            with self.assertRaisesRegex(ValueError, "缺少文件"):
                data.restore(self.backup)
            (self.backup / "database.sql").write_bytes(b"broken")
            with self.assertRaisesRegex(ValueError, "SQL 校验失败"):
                data.restore(self.backup)
            docker.assert_not_called()

    def test_restore_never_overwrites_existing_data(self):
        data.backup(self.backup)
        with patch.object(data.subprocess, "run") as run:
            for containers, volumes, message in [
                (b"web", b"", "目标已有容器"),
                (b"", b"test-volume\n", "数据库卷"),
                (b"", b"", "封面目录已有文件"),
            ]:
                with self.subTest(message=message), patch.object(data, "output", side_effect=[containers, volumes]):
                    with self.assertRaisesRegex(ValueError, message):
                        data.restore(self.backup)
            run.assert_not_called()
