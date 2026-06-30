const https = require('https');

const options = {
  hostname: 'generativelanguage.googleapis.com',
  path: '/v1beta/models?key=AIzaSyBpmdTGxe4O7sQ-yQlnMzrTgqTmaEgClZs',
  method: 'GET'
};

const req = https.request(options, res => {
  let body = '';
  res.on('data', d => body += d);
  res.on('end', () => {
      const data = JSON.parse(body);
      data.models.forEach(m => console.log(m.name));
  });
});

req.on('error', error => console.error(error));
req.end();
