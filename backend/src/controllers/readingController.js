const { Reading, Session } = require('../models');

/**
 * Uploads cellular channel telemetry readings (Supports single values or array batches).
 * POST /readings
 */
exports.uploadReadings = async (req, res) => {
  try {
    const payload = req.body;
    let itemsToProcess = [];

    // Flexibly handles single objects and serialized array packages
    if (Array.isArray(payload)) {
      itemsToProcess = payload;
    } else if (payload && typeof payload === 'object') {
      itemsToProcess = [payload];
    } else {
      return res.status(400).json({
        success: false,
        error: 'Invalid payload. Expecting a single reading object or an array of measurements.'
      });
    }

    if (itemsToProcess.length === 0) {
      return res.status(400).json({
        success: false,
        error: 'Empty telemetry measurements package received.'
      });
    }

    // Capture and group session IDs referencing this upload batch
    const uniqueSessionIds = [...new Set(itemsToProcess.map(item => item.session_id).filter(Boolean))];

    // Auto-create/ensure sessions exist for incoming readings (Robust resilience fallback)
    for (const sId of uniqueSessionIds) {
      const exists = await Session.findByPk(sId);
      if (!exists) {
        await Session.create({
          id: sId,
          start_time: new Date(),
          duration: 'Simulated',
          upload_status: 'Synced'
        });
      }
    }

    // Model map helper to convert different cases from Kotlin/Android mappings
    const readingsToInsert = itemsToProcess.map(item => {
      return {
        session_id: item.session_id,
        timestamp: item.timestamp || Date.now(),
        latitude: parseFloat(item.latitude),
        longitude: parseFloat(item.longitude),
        // Support both upper case and lower case parameter signatures
        RSRP: parseInt(item.RSRP !== undefined ? item.RSRP : (item.rsrp !== undefined ? item.rsrp : -120)),
        RSRQ: parseInt(item.RSRQ !== undefined ? item.RSRQ : (item.rsrq !== undefined ? item.rsrq : -20)),
        SINR: parseInt(item.SINR !== undefined ? item.SINR : (item.sinr !== undefined ? item.sinr : -10)),
        RSSI: item.RSSI !== undefined ? parseInt(item.RSSI) : (item.rssi !== undefined ? parseInt(item.rssi) : null),
        cell_id: item.cell_id || item.cellId || 'Tower-A',
        operator_name: item.operator_name || item.operatorName || 'Unknown Operator',
        network_type: item.network_type || item.networkType || '5G',
        gps_accuracy: parseFloat(item.gps_accuracy !== undefined ? item.gps_accuracy : (item.gpsAccuracy !== undefined ? item.gpsAccuracy : 0.0))
      };
    });

    // Validations scan
    for (const r of readingsToInsert) {
      if (isNaN(r.latitude) || isNaN(r.longitude)) {
        return res.status(400).json({
          success: false,
          error: 'Critical: Geographical coordinates latitude and longitude must be valid floating decimals.'
        });
      }
    }

    // Bulk creation in a single transaction
    const inserted = await Reading.bulkCreate(readingsToInsert);

    return res.status(200).json({
      success: true,
      message: `${inserted.length} signal readings synchronized successfully to central Postgres server.`,
      uploadedCount: inserted.length
    });
  } catch (error) {
    console.error('Error in uploadReadings:', error);
    return res.status(500).json({
      success: false,
      error: 'Internal server error while syncing measurements.',
      details: error.message
    });
  }
};

/**
 * Fetches all telemetry readings referencing a specific session.
 * GET /readings/:sessionId
 */
exports.getReadingsBySession = async (req, res) => {
  try {
    const { sessionId } = req.params;

    if (!sessionId) {
      return res.status(400).json({
        success: false,
        error: 'Missing required session identifier path parameter.'
      });
    }

    const readings = await Reading.findAll({
      where: { session_id: sessionId },
      order: [['timestamp', 'ASC']]
    });

    return res.status(200).json({
      success: true,
      count: readings.length,
      data: readings
    });
  } catch (error) {
    console.error('Error in getReadingsBySession:', error);
    return res.status(500).json({
      success: false,
      error: 'Internal server error while fetching readings for session.',
      details: error.message
    });
  }
};
