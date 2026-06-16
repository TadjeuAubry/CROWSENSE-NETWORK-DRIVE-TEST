const sequelize = require('../config/db');
const Session = require('./Session');
const Reading = require('./Reading');
const CoveragePrediction = require('./CoveragePrediction');

// Models container object
const db = {
  sequelize,
  Session,
  Reading,
  CoveragePrediction
};

module.exports = db;
