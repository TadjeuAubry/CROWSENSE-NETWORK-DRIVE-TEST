const { DataTypes } = require('sequelize');
const sequelize = require('../config/db');

/**
 * CoveragePrediction Schema definition
 * Holds post-collection aggregated grids mapping geographic coverage zones and RSRP signals.
 */
const CoveragePrediction = sequelize.define('CoveragePrediction', {
  id: {
    type: DataTypes.INTEGER,
    autoIncrement: true,
    primaryKey: true
  },
  zone_id: {
    type: DataTypes.STRING,
    allowNull: false,
    comment: 'Grid index or visual coordinate zone cluster label'
  },
  coverage_class: {
    type: DataTypes.STRING,
    allowNull: false,
    comment: 'Aggregated evaluation class (Good, Average, Poor, Coverage Hole)'
  },
  rsrp_threshold: {
    type: DataTypes.INTEGER,
    allowNull: false,
    comment: 'The minimum reference received signal threshold associated with this prediction'
  }
}, {
  tableName: 'coverage_predictions',
  timestamps: true,
  underscored: true
});

module.exports = CoveragePrediction;
