module.exports = {
  mongodb: {
    url: 'mongodb://localhost:27017',
    databaseName: 'shopping_cart',
    options: {}
  },
  migrationsDir: 'cart-service',
  changelogCollectionName: 'changelog',
  lockCollectionName: 'changelog_lock',
  lockTtl: 3600,
  migrationFileExtension: '.js',
  moduleSystem: 'commonjs'
};
