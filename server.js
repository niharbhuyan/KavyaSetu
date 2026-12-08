const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = 3000;
const PUBLIC_DIR = path.join(__dirname, 'public');
const DOWNLOAD_STATS_FILE = '/tmp/kavya_download_stats.json';

const TRACKABLE_VERSIONS = {
  'v1.6.0': { code: '16', label: 'v1.6.0 (Production AAB • Latest)', defaultCount: 42 },
  'v1.5.0': { code: '15', label: 'v1.5.0 (R8 Full Mode & Spring Toasts)', defaultCount: 36 },
  'v1.4.0': { code: '14', label: 'v1.4.0 (4K UHD + Live Mehfil & AI)', defaultCount: 18 },
  'v1.2.6': { code: '10', label: 'v1.2.6 (Cloud Sync & Dynamic Links)', defaultCount: 64 },
  'v1.2.5': { code: '9', label: 'v1.2.5 (Cloud Vault & Sync)', defaultCount: 29 },
  'v1.2.4': { code: '8', label: 'v1.2.4 (AI Studio & 3D Mehfil)', defaultCount: 17 },
  'v1.2.1': { code: '4', label: 'v1.2.1 (Offline Vault Update)', defaultCount: 11 },
  'v1.1.0': { code: '2', label: 'v1.1.0 (Multilingual Poetry)', defaultCount: 8 },
  'v1.0.0': { code: '1', label: 'v1.0.0 (Initial Play Release)', defaultCount: 5 },
  'b0be_upload_key': { code: 'cert', label: 'Upload Key Cert (.pem)', defaultCount: 4 }
};

function createInitialStats() {
  const counts = {};
  for (const [ver, meta] of Object.entries(TRACKABLE_VERSIONS)) {
    counts[ver] = meta.defaultCount;
  }
  return {
    counts,
    updatedAt: new Date().toISOString()
  };
}

function loadDownloadStats() {
  try {
    if (fs.existsSync(DOWNLOAD_STATS_FILE)) {
      const parsed = JSON.parse(fs.readFileSync(DOWNLOAD_STATS_FILE, 'utf8'));
      const stats = createInitialStats();
      if (parsed && parsed.counts && typeof parsed.counts === 'object') {
        for (const ver of Object.keys(TRACKABLE_VERSIONS)) {
          const val = Number(parsed.counts[ver]);
          if (Number.isFinite(val) && val >= 0) {
            stats.counts[ver] = Math.floor(val);
          }
        }
      }
      if (typeof parsed.updatedAt === 'string') {
        stats.updatedAt = parsed.updatedAt;
      }
      return stats;
    }
  } catch (err) {
    console.warn('Could not read download stats store, initializing defaults:', err.message);
  }
  const initial = createInitialStats();
  saveDownloadStats(initial);
  return initial;
}

function saveDownloadStats(stats) {
  try {
    const tmpPath = `${DOWNLOAD_STATS_FILE}.tmp`;
    fs.writeFileSync(tmpPath, JSON.stringify(stats, null, 2), 'utf8');
    fs.renameSync(tmpPath, DOWNLOAD_STATS_FILE);
  } catch (err) {
    console.warn('Failed to persist download stats:', err.message);
  }
}

function buildTelemetryPayload(stats) {
  const versions = Object.entries(TRACKABLE_VERSIONS).map(([version, meta]) => ({
    version,
    code: meta.code,
    label: meta.label,
    downloads: stats.counts[version] || 0
  }));
  const totalDownloads = versions.reduce((sum, item) => sum + item.downloads, 0);
  const topEntry = versions.reduce(
    (best, item) => (item.downloads > best.downloads ? item : best),
    versions[0]
  );
  return {
    totalDownloads,
    topVersion: topEntry ? topEntry.version : 'v1.6.0',
    updatedAt: stats.updatedAt,
    versions
  };
}

// In-memory cache for GitHub build status
let buildStatusCache = {
  data: null,
  timestamp: 0,
  ttlMs: 20000 // 20 seconds cache to avoid GitHub rate limits
};

function fetchGitHubBuildStatus(callback) {
  const now = Date.now();
  if (buildStatusCache.data && (now - buildStatusCache.timestamp < buildStatusCache.ttlMs)) {
    return callback(null, buildStatusCache.data);
  }

  const https = require('https');
  const options = {
    hostname: 'api.github.com',
    path: '/repos/niharbhuyan/KavyaSetu/actions/runs?per_page=10',
    headers: {
      'User-Agent': 'KavyaSetu-Status-Monitor',
      'Accept': 'application/vnd.github.v3+json'
    }
  };

  const req = https.get(options, (res) => {
    let rawData = '';
    res.on('data', chunk => { rawData += chunk; });
    res.on('end', () => {
      try {
        if (res.statusCode !== 200) {
          throw new Error(`GitHub API returned status code ${res.statusCode}`);
        }
        const json = JSON.parse(rawData);
        const runs = json.workflow_runs || [];
        if (runs.length === 0) {
          const fallback = {
            status: 'Unknown',
            health: 'unknown',
            message: 'No GitHub Actions workflow runs found',
            runs: []
          };
          buildStatusCache = { data: fallback, timestamp: now, ttlMs: 20000 };
          return callback(null, fallback);
        }

        const latest = runs[0];
        let health = 'Unknown';
        if (latest.status === 'in_progress') {
          health = 'Running';
        } else if (latest.status === 'queued' || latest.status === 'waiting' || latest.status === 'requested') {
          health = 'Queued';
        } else if (latest.status === 'completed') {
          if (latest.conclusion === 'success') {
            health = 'Passed';
          } else if (latest.conclusion === 'failure' || latest.conclusion === 'timed_out' || latest.conclusion === 'startup_failure') {
            health = 'Failed';
          } else if (latest.conclusion === 'cancelled') {
            health = 'Cancelled';
          } else {
            health = latest.conclusion || 'Completed';
          }
        }

        const formattedRuns = runs.map(r => {
          let runHealth = 'Unknown';
          if (r.status === 'in_progress') runHealth = 'Running';
          else if (r.status === 'queued') runHealth = 'Queued';
          else if (r.status === 'completed') {
            if (r.conclusion === 'success') runHealth = 'Passed';
            else if (r.conclusion === 'failure') runHealth = 'Failed';
            else runHealth = r.conclusion || 'Completed';
          }

          return {
            id: r.id,
            name: r.name,
            health: runHealth,
            status: r.status,
            conclusion: r.conclusion,
            branch: r.head_branch,
            commit: r.head_sha ? r.head_sha.substring(0, 7) : '',
            commitMessage: r.head_commit ? r.head_commit.message.split('\n')[0] : (r.display_title || ''),
            author: r.head_commit?.author?.name || r.actor?.login || 'niharbhuyan',
            htmlUrl: r.html_url,
            logsUrl: `${r.html_url}`,
            createdAt: r.created_at,
            updatedAt: r.updated_at,
            runNumber: r.run_number
          };
        });

        const result = {
          health, // 'Passed', 'Running', 'Failed', 'Queued', etc.
          latestRun: formattedRuns[0],
          repo: 'niharbhuyan/KavyaSetu',
          repoUrl: 'https://github.com/niharbhuyan/KavyaSetu',
          totalRuns: json.total_count || formattedRuns.length,
          runs: formattedRuns.slice(0, 5),
          serverTime: new Date().toISOString()
        };

        buildStatusCache = { data: result, timestamp: now, ttlMs: 20000 };
        callback(null, result);
      } catch (err) {
        callback(err, null);
      }
    });
  });

  req.on('error', (e) => {
    callback(e, null);
  });
  req.setTimeout(5000, () => {
    req.abort();
    callback(new Error('GitHub API request timed out'), null);
  });
}

process.on('uncaughtException', (err) => {
  console.error('Unhandled exception caught:', err.message);
});
process.on('unhandledRejection', (reason, promise) => {
  console.error('Unhandled rejection caught:', reason);
});

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.md': 'text/markdown; charset=utf-8',
  '.txt': 'text/plain; charset=utf-8',
  '.pem': 'application/x-pem-file',
  '.aab': 'application/octet-stream',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.apk': 'application/vnd.android.package-archive',
  '.jks': 'application/octet-stream',
};

const server = http.createServer((req, res) => {
  console.log('[HTTP_REQ]', new Date().toISOString(), req.method, req.url, 'from', req.headers['user-agent'] || 'unknown');
  res.on('error', (err) => {
    console.error('Response error:', err.message);
  });
  req.on('error', (err) => {
    console.error('Request error:', err.message);
  });

  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, HEAD, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, *');

  if (req.method === 'OPTIONS') {
    res.writeHead(204);
    res.end();
    return;
  }

  let reqPath = decodeURIComponent(req.url.split('?')[0]);
  const normalizedPath = reqPath.toLowerCase().replace(/\/+$/, '');
  if (normalizedPath === '/app-ads.txt' || normalizedPath === '/ads.txt') {
    const appAdsContent = 'google.com, pub-4880243637225183, DIRECT, f08c47fec0942fa0\n';
    res.writeHead(200, {
      'Content-Type': 'text/plain; charset=utf-8',
      'Content-Length': Buffer.byteLength(appAdsContent, 'utf8'),
      'Cache-Control': 'public, max-age=3600',
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET, HEAD, OPTIONS',
      'X-Content-Type-Options': 'nosniff'
    });
    if (req.method === 'HEAD') {
      res.end();
      return;
    }
    res.end(appAdsContent);
    return;
  }

  if (normalizedPath === '/api/analytics-config') {
    const rawId = (process.env.GA_MEASUREMENT_ID || '').trim();
    const isValidGaId = /^G-[A-Z0-9]{6,15}$/i.test(rawId);
    const measurementId = isValidGaId ? rawId.toUpperCase() : '';
    res.writeHead(200, {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-store',
      'Access-Control-Allow-Origin': '*'
    });
    if (req.method === 'HEAD') {
      res.end();
      return;
    }
    res.end(JSON.stringify({
      measurementId,
      configured: Boolean(measurementId)
    }));
    return;
  }

  if (normalizedPath === '/api/download-stats') {
    if (req.method !== 'GET' && req.method !== 'HEAD') {
      res.writeHead(405, { 'Content-Type': 'application/json; charset=utf-8' });
      res.end(JSON.stringify({ error: 'Method Not Allowed' }));
      return;
    }
    const payload = buildTelemetryPayload(loadDownloadStats());
    res.writeHead(200, {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-store',
      'Access-Control-Allow-Origin': '*'
    });
    if (req.method === 'HEAD') {
      res.end();
      return;
    }
    res.end(JSON.stringify(payload));
    return;
  }

  if (normalizedPath === '/api/download-track') {
    if (req.method !== 'POST') {
      res.writeHead(405, { 'Content-Type': 'application/json; charset=utf-8' });
      res.end(JSON.stringify({ error: 'Method Not Allowed' }));
      return;
    }
    let bodyRaw = '';
    let aborted = false;
    req.on('data', (chunk) => {
      if (aborted) return;
      bodyRaw += chunk;
      if (Buffer.byteLength(bodyRaw, 'utf8') > 2048) {
        aborted = true;
        res.writeHead(413, { 'Content-Type': 'application/json; charset=utf-8' });
        res.end(JSON.stringify({ error: 'Payload Too Large' }));
        req.destroy();
      }
    });
    req.on('end', () => {
      if (aborted) return;
      try {
        const parsed = bodyRaw ? JSON.parse(bodyRaw) : {};
        const version = typeof parsed.version === 'string' ? parsed.version.trim() : '';
        if (!Object.prototype.hasOwnProperty.call(TRACKABLE_VERSIONS, version)) {
          res.writeHead(400, { 'Content-Type': 'application/json; charset=utf-8' });
          res.end(JSON.stringify({ error: 'Unsupported version identifier' }));
          return;
        }
        const stats = loadDownloadStats();
        stats.counts[version] = (Number(stats.counts[version]) || 0) + 1;
        stats.updatedAt = new Date().toISOString();
        saveDownloadStats(stats);
        res.writeHead(200, {
          'Content-Type': 'application/json; charset=utf-8',
          'Cache-Control': 'no-store',
          'Access-Control-Allow-Origin': '*'
        });
        res.end(JSON.stringify({
          ok: true,
          version,
          count: stats.counts[version],
          updatedAt: stats.updatedAt
        }));
      } catch (err) {
        res.writeHead(400, { 'Content-Type': 'application/json; charset=utf-8' });
        res.end(JSON.stringify({ error: 'Invalid JSON payload' }));
      }
    });
    return;
  }

  if (normalizedPath === '/api/github/build-status' || normalizedPath === '/api/build-status') {
    fetchGitHubBuildStatus((err, data) => {
      if (err) {
        res.writeHead(500, {
          'Content-Type': 'application/json; charset=utf-8',
          'Access-Control-Allow-Origin': '*'
        });
        res.end(JSON.stringify({
          error: true,
          message: err.message,
          health: 'Failed',
          status: 'Error'
        }));
        return;
      }
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'public, max-age=15',
        'Access-Control-Allow-Origin': '*'
      });
      res.end(JSON.stringify(data));
    });
    return;
  }

  if (reqPath === '/' || reqPath === '') {
    reqPath = '/index.html';
  }

  const safePath = path.normalize(reqPath).replace(/^(\.\.[\/\\])+/, '');
  const filePath = path.join(PUBLIC_DIR, safePath);

  if (!filePath.startsWith(PUBLIC_DIR)) {
    res.writeHead(403, { 'Content-Type': 'text/plain' });
    res.end('Forbidden');
    return;
  }

  fs.stat(filePath, (err, stats) => {
    if (err || !stats.isFile()) {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      res.end('File Not Found');
      return;
    }

    const ext = path.extname(filePath).toLowerCase();
    const contentType = MIME_TYPES[ext] || 'application/octet-stream';
    const filename = path.basename(filePath);

    res.setHeader('Accept-Ranges', 'bytes');
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Access-Control-Expose-Headers', 'Content-Length, Content-Disposition, Content-Range');

    const range = req.headers.range;
    if (range) {
      const parts = range.replace(/bytes=/, '').split('-');
      const start = parseInt(parts[0], 10);
      const end = parts[1] ? parseInt(parts[1], 10) : stats.size - 1;
      const chunksize = (end - start) + 1;
      const headers = {
        'Content-Range': `bytes ${start}-${end}/${stats.size}`,
        'Content-Length': chunksize,
        'Content-Type': contentType,
        'Cache-Control': 'public, max-age=3600',
      };
      if (ext === '.aab' || ext === '.apk' || ext === '.jks') {
        headers['Content-Disposition'] = `attachment; filename="${filename}"`;
      }
      res.writeHead(206, headers);
      const stream = fs.createReadStream(filePath, { start, end, highWaterMark: 128 * 1024 });
      stream.on('error', (e) => {
        if (!res.headersSent) res.writeHead(500);
        res.end();
      });
      req.on('close', () => {
        if (!stream.destroyed) stream.destroy();
      });
      stream.pipe(res);
      return;
    }

    const headers = {
      'Content-Type': contentType,
      'Content-Length': stats.size,
      'Cache-Control': 'public, max-age=3600',
    };
    if (ext === '.aab' || ext === '.apk' || ext === '.jks' || ext === '.pem') {
      headers['Content-Disposition'] = `attachment; filename="${filename}"`;
    }
    res.writeHead(200, headers);
    if (req.method === 'HEAD') {
      res.end();
      return;
    }
    const stream = fs.createReadStream(filePath, { highWaterMark: 128 * 1024 });
    stream.on('error', (e) => {
      if (!res.headersSent) res.writeHead(500);
      res.end();
    });
    req.on('close', () => {
      if (!stream.destroyed) stream.destroy();
    });
    stream.pipe(res);
  });
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`Robust public download server running on http://0.0.0.0:${PORT}`);
});
