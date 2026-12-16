// Opens the editor page with a script added at its end in headless Chrome, and returns the console lines.
// Chrome is looked up in the usual places; set CHROME to its path to use another one.
const fs = require('fs'), os = require('os'), path = require('path'), { pathToFileURL } = require('url'), { spawnSync } = require('child_process');
const chrome = [process.env.CHROME, 'C:/Program Files/Google/Chrome/Application/chrome.exe', '/usr/bin/google-chrome',
  '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'].find(p => p && fs.existsSync(p));

module.exports = function runInPage(script, { args = [], timeout }) {
  if (!chrome) throw new Error('Chrome not found. Set CHROME to its path.');
  const page = fs.readFileSync(path.join(__dirname, '../index.html'), 'utf8');
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'dmb-editor-')), out = path.join(dir, 'page.html');
  try {
    fs.writeFileSync(out, page.replace(/<\/body>\s*<\/html>\s*$/, () => `<script>\n${script}\n</script>\n</body>\n</html>\n`));
    // Chrome's sandbox may be unavailable on a CI runner.
    const sandbox = process.env.CI ? ['--no-sandbox'] : [];
    const r = spawnSync(chrome, ['--headless=new', '--no-first-run', ...sandbox, '--enable-logging=stderr', '--v=0', ...args,
      '--user-data-dir=' + path.join(dir, 'profile'), '--dump-dom', pathToFileURL(out).href], { encoding: 'utf8', timeout, maxBuffer: 1 << 28 });
    if (r.error) console.error(String(r.error));
    return String(r.stderr || '').split(/\r?\n/);
  } finally {
    fs.rmSync(dir, { recursive: true, force: true, maxRetries: 10, retryDelay: 200 });
  }
};
