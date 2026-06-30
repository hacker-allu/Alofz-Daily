const https = require('https');

const data = JSON.stringify({
  contents: [{ parts: [{ text: 'Hello' }] }]
});

const options = {
  hostname: 'generativelanguage.googleapis.com',
  path: '/v1beta/models/gemini-2.0-flash:generateContent?key=AIzaSyBpmdTGxe4O7sQ-yQlnMzrTgqTmaEgClZs',
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Content-Length': data.length
  }
};

const req = https.request(options, res => {
  console.log(`statusCode: ${res.statusCode}`);
  let body = '';
  res.on('data', d => body += d);
  res.on('end', () => console.log(body));
});

req.on('error', error => console.error(error));
req.write(data);
req.end();
