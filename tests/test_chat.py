"""Integration tests for the Java server using local TCP connections."""
import pathlib
import socket
import subprocess
import time
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]


class ChatTests(unittest.TestCase):
    def setUp(self):
        with socket.socket() as probe:
            probe.bind(('127.0.0.1', 0))
            self.port = probe.getsockname()[1]
        self.server = subprocess.Popen(
            ['java', '-cp', str(ROOT / 'bin'), 'ChatServer', str(self.port)],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        self.addCleanup(self.stop_server)
        for _ in range(100):
            try:
                with socket.create_connection(('127.0.0.1', self.port), timeout=0.2):
                    return
            except OSError:
                time.sleep(0.05)
        self.fail('Server did not start')

    def stop_server(self):
        self.server.terminate()
        self.server.wait(timeout=5)

    def connect(self, name):
        sock = socket.create_connection(('127.0.0.1', self.port), timeout=3)
        reader = sock.makefile('rb')
        self.addCleanup(sock.close)
        self.addCleanup(reader.close)
        sock.sendall((name + '\n').encode())
        return sock, reader

    def test_messages_and_departure(self):
        alice, ar = self.connect('Alice')
        self.assertEqual(ar.readline(), b'OK\n')
        self.assertIn(b'Alice joined', ar.readline())
        bob, br = self.connect('Bob')
        self.assertEqual(br.readline(), b'OK\n')
        self.assertIn(b'Bob joined', br.readline())
        self.assertIn(b'Bob joined', ar.readline())
        bob.sendall('Bonjour café\n'.encode())
        self.assertEqual(ar.readline().decode(), 'Bob: Bonjour café\n')
        self.assertEqual(br.readline().decode(), 'Bob: Bonjour café\n')
        bob.sendall(b'/quit\n')
        self.assertIn(b'Bob left', ar.readline())

    def test_duplicate_username(self):
        _, ar = self.connect('Alice')
        self.assertEqual(ar.readline(), b'OK\n')
        _, br = self.connect('alice')
        self.assertIn(b'ERROR Username already in use', br.readline())

    def test_invalid_username(self):
        _, reader = self.connect('bad name')
        self.assertIn(b'ERROR Invalid username', reader.readline())

    def test_oversized_message(self):
        sock, reader = self.connect('Alice')
        self.assertEqual(reader.readline(), b'OK\n')
        reader.readline()
        sock.sendall(b'x' * 501 + b'\n')
        self.assertEqual(reader.readline(), b'')

    def test_abrupt_disconnect(self):
        _, ar = self.connect('Alice')
        ar.readline(); ar.readline()
        bob, br = self.connect('Bob')
        br.readline(); br.readline(); ar.readline()
        bob.shutdown(socket.SHUT_RDWR)
        self.assertIn(b'Bob left', ar.readline())


if __name__ == '__main__':
    unittest.main(verbosity=2)
