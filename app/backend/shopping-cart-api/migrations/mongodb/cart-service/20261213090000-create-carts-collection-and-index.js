module.exports = {
  async up(db) {
    await db.collection('carts').createIndex(
      { userId: 1 },
      { unique: true, name: 'uq_carts_user_id' }
    );
  },

  async down(db) {
    await db.collection('carts').dropIndex('uq_carts_user_id');
  }
};
