import subprocess
import unittest
from unittest import mock
import importlib.util
from pathlib import Path

spec = importlib.util.spec_from_file_location('pair_pin', Path(__file__).resolve().parents[1] / 'tools/pair_pin.py')
pair_pin = importlib.util.module_from_spec(spec)
spec.loader.exec_module(pair_pin)


def listing(rows):
    return subprocess.CompletedProcess([], 0, 'List of devices attached\n' + rows + '\n', '')


class PairPin(unittest.TestCase):
    def test_select(self):
        for rows, target, expected in [
                ('tv:5555\tdevice\r\n', None, 'tv:5555'),
                ('phone\tdevice\ntv\tdevice', 'tv', 'tv'),
                ('phone\toffline\ntv\tdevice', 'tv', 'tv')]:
            with mock.patch.object(subprocess, 'run', return_value=listing(rows)):
                self.assertEqual(pair_pin.select_serial('adb', target), expected)

    def test_reject_before_pin(self):
        for rows in ['', 'tv\tunauthorized', 'tv\toffline', 'tv\trecovery', 'tv\tdevice\nphone\tdevice',
                     'tv\tdevice\nphone\toffline', 'tv\tdevice\ntv\tdevice']:
            with mock.patch.object(subprocess, 'run', return_value=listing(rows)) as run, \
                    mock.patch.object(pair_pin.getpass, 'getpass') as prompt, \
                    mock.patch.object(pair_pin.sys, 'argv', ['pair_pin.py']), \
                    mock.patch.object(pair_pin.sys.stdin, 'isatty', return_value=True):
                with self.assertRaises(SystemExit):
                    pair_pin.main()
                prompt.assert_not_called()
                self.assertEqual(run.call_count, 1)
        with mock.patch.object(subprocess, 'run', return_value=listing('phone\tdevice')):
            with self.assertRaises(SystemExit):
                pair_pin.select_serial('adb', 'tv')

    def test_target_fixed_and_digits_on_stdin(self):
        for args in [[], ['-s','tv'], ['--serial','tv']]:
            with mock.patch.object(subprocess, 'run', side_effect=[
                    listing('tv\tdevice'), subprocess.CompletedProcess([], 0, b'', b'')]) as run, \
                    mock.patch.object(pair_pin.getpass, 'getpass', return_value='0123'), \
                    mock.patch.object(pair_pin.sys, 'argv', ['pair_pin.py','--adb','my-adb']+args), \
                    mock.patch.object(pair_pin.sys.stdin, 'isatty', return_value=True), \
                    mock.patch('builtins.print') as output:
                pair_pin.main()
                self.assertEqual(run.call_args.args[0], ['my-adb','-s','tv','shell','-T','content','write',
                    '--uri','content://local.tv.hue.tvapi/pin'])
                self.assertEqual(run.call_args.kwargs['input'], b'0123')
                self.assertNotIn('0123', str(output.call_args_list))
                self.assertIn('Request PIN', str(output.call_args_list))
