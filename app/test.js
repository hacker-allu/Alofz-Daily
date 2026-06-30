const https = require('https');

const options = {
  hostname: 'generativelanguage.googleapis.com',
  path: '/v1beta/models?key=AIzaSyBpmdTGxe4O7sQ-yQlnMzrTgqTmaEgClZs',
  method: 'GET'
};

const req = https.request(options, res => {
  console.log(`statusCode: ${res.statusCode}`);
  res.on('data', d => process.stdout.write(d));
});

req.on('error', error => console.error(error));
req.end();
