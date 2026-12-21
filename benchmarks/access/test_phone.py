"""Exercise report extraction using synthetic command output."""
import unittest
from unittest.mock import patch

import phone


class ReportTest(unittest.TestCase):
    @patch('phone.adb', return_value='')
    def test_absent(self, adb):
        with self.assertRaises(SystemExit):
            phone.report()

    @patch('phone.adb', side_effect=['device', 'sample', '12', 'android.sensor.light', ''])
    def test_missing_package(self, adb):
        self.assertFalse(phone.report(True)['base_apk_found'])
        self.assertEqual(adb.call_count, 5)

    @patch('phone.subprocess.run', side_effect=OSError)
    @patch('phone.adb', side_effect=[
        'device', 'sample', '12', 'android.sensor.light private text',
        'package:/data/app/stub/base.apk', 'versionName=0.9.0 versionCode=9',
        'reason=4 (CRASH) reason=6 (ANR) private text'])
    def test_read_only(self, adb, pull):
        result = phone.report()
        self.assertEqual(result['reported_sensor_types'], ['android.sensor.light'])
        self.assertEqual(result['historical_exit_counts'], {'crash': 1, 'native_crash': 0, 'anr': 1})
        self.assertEqual(result['version_code'], '9')
        self.assertNotIn('private', str(result))
        self.assertNotIn('launch_status', result)

    @patch('phone.subprocess.run', side_effect=OSError)
    @patch('phone.adb', side_effect=[
        'device', 'sample', '12', '', 'package:/data/app/stub/base.apk', '',
        'Status: ok\nLaunchState: COLD\nTotalTime: 125', ''])
    def test_launch(self, adb, pull):
        result = phone.report(True)
        self.assertEqual(result['total_time_ms'], '125')
        self.assertEqual(result['launch_state'], 'COLD')
        self.assertIsNone(result['historical_exit_counts'])
