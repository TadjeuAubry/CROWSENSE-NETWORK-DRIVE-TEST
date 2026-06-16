const { Session, Reading } = require('../models');

/**
 * Creates or registers a new crowdsensing session.
 * POST /sessions
 */
exports.createSession = async (req, res) => {
  try {
    const { id, start_time, end_time, duration, upload_status } = req.body;

    if (!id) {
      return res.status(400).json({
        success: false,
        error: 'Missing mandatory session "id" parameter.'
      });
    }

    // Check if session already exists (Idempotence pattern for network resilience)
    let session = await Session.findByPk(id);

    if (session) {
      // Update existing session metadata (e.g., end time and duration when sync completes)
      await session.update({
        end_time: end_time || session.end_time,
        duration: duration || session.duration,
        upload_status: upload_status || 'Synced'
      });
    } else {
      // Create new session instance
      session = await Session.create({
        id,
        start_time: start_time || new Date(),
        end_time: end_time || null,
        duration: duration || null,
        upload_status: upload_status || 'Synced'
      });
    }

    return res.status(200).json({
      success: true,
      message: 'Session registered successfully.',
      data: session
    });
  } catch (error) {
    console.error('Error in createSession:', error);
    return res.status(500).json({
      success: false,
      error: 'Internal server error while creating session.',
      details: error.message
    });
  }
};

/**
 * Retrieves all registered telemetry sessions ordered by start time.
 * GET /sessions
 */
exports.getAllSessions = async (req, res) => {
  try {
    const sessions = await Session.findAll({
      order: [['start_time', 'DESC']],
      include: [
        {
          model: Reading,
          as: 'readings',
          attributes: ['id'] // Include minimal data just for counting
        }
      ]
    });

    // Format output including computed reading count for clean developer dashboards
    const formattedSessions = sessions.map(session => {
      const data = session.toJSON();
      data.readingCount = data.readings ? data.readings.length : 0;
      delete data.readings;
      return data;
    });

    return res.status(200).json({
      success: true,
      count: formattedSessions.length,
      data: formattedSessions
    });
  } catch (error) {
    console.error('Error in getAllSessions:', error);
    return res.status(500).json({
      success: false,
      error: 'Internal server error while fetching sessions.',
      details: error.message
    });
  }
};
