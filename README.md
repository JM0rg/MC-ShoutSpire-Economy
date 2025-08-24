# ShoutSpire Economy Plugin

A medieval fantasy economy plugin for Paper Minecraft servers featuring physical gold coins and a comprehensive banking system.

## Features

### 🪙 Physical Gold Coins
- Custom gold coin items with configurable textures
- Convert gold ingots to gold coins using refineries
- Physical coins can be lost on death (unless auto-deposited)
- Right-click with coins to quickly deposit them

### 🏭 Gold Refineries
- Custom refinery blocks that process gold ingots into coins
- Configurable processing time and conversion rates
- Optional fuel requirements
- Automatic processing with progress indicators
- Persistent refinery locations stored in database

### 🏦 Banking System
- Deposit physical coins into virtual balance
- Withdraw virtual balance as physical coins
- Virtual balance is safe from death
- Configurable transaction fees
- Balance limits and starting balances
- Auto-deposit coins on death (configurable)

### 📊 Balance Display
- Real-time balance display via action bar, boss bar, or scoreboard
- Configurable update intervals and formatting
- Multiple display types supported

### 🔌 Plugin Integration
- Full Vault economy API support
- Compatible with other economy plugins
- Comprehensive permission system

### 💾 Data Persistence
- SQLite or MySQL database support
- Automatic data saving every 5 minutes
- Player balance tracking
- Refinery location storage

## Installation

1. Download the latest `MC-ShoutSpire-Economy-1.0.0.jar` from releases
2. Place it in your server's `plugins` folder
3. Start your server to generate the configuration files
4. Configure the plugin in `plugins/ShoutSpireEconomy/config.yml`
5. Restart your server

## Requirements

- Paper/Spigot 1.21.8+
- Java 21+
- Optional: Vault plugin for economy integration

## Commands

### Player Commands
- `/economy` or `/bal` - Show your balance
- `/economy <player>` - Show another player's balance (with permission)
- `/bank` - Access banking system help
- `/bank balance` - Show detailed balance information
- `/bank deposit [amount]` - Deposit physical coins (omit amount for all)
- `/bank withdraw <amount>` - Withdraw coins as physical items

### Admin Commands
- `/economyadmin set <player> <amount>` - Set player's balance
- `/economyadmin add <player> <amount>` - Add to player's balance
- `/economyadmin remove <player> <amount>` - Remove from player's balance
- `/economyadmin reload` - Reload configuration
- `/economyadmin info` - Show economy statistics
- `/refinery give [player] [amount]` - Give refinery blocks
- `/refinery info` - Show refinery information

## Permissions

- `shoutspire.economy.use` - Use basic economy features (default: true)
- `shoutspire.economy.bank` - Use banking system (default: true)
- `shoutspire.economy.refinery` - Use refineries (default: true)
- `shoutspire.economy.balance.others` - View other players' balances
- `shoutspire.economy.admin` - Access admin commands (default: op)

## Configuration

The plugin is highly configurable through `config.yml`. Key settings include:

### Gold Coins
```yaml
gold-coin:
  base-item: GOLD_NUGGET
  display-name: "&6&lGold Coin"
  custom-model-data: 1001
  enchanted-glow: true
```

### Refineries
```yaml
refinery:
  block-type: BLAST_FURNACE
  processing:
    process-time: 60  # ticks
    ingots-per-coin: 1
    max-batch-size: 64
  fuel:
    required: false
```

### Banking
```yaml
banking:
  starting-balance: 0
  max-balance: 1000000
  auto-deposit-on-death: true
  transaction-fees:
    enabled: false
```

### Balance Display
```yaml
balance-display:
  type: ACTION_BAR  # ACTION_BAR, BOSS_BAR, SCOREBOARD
  update-interval: 20
  format: "&6⚜ &e{balance} Gold Coins &6⚜"
```

## How to Use

### For Players

1. **Getting Gold Coins:**
   - Mine gold ore and smelt into gold ingots
   - Place gold ingots in a refinery to convert to coins
   - Wait for processing to complete

2. **Banking:**
   - Shift + Right-click with gold coins to quick deposit
   - Use `/bank deposit` to deposit specific amounts
   - Use `/bank withdraw <amount>` to get physical coins
   - Virtual balance is displayed above your health bar

3. **Trading:**
   - Physical coins can be dropped and traded
   - Virtual balance is used for plugin transactions
   - Balance is safe from death when virtual

### For Admins

1. **Setting Up Refineries:**
   - Use `/refinery give` to get refinery blocks
   - Place them like normal blocks
   - Players can right-click to access the interface

2. **Managing Economy:**
   - Use `/economyadmin` commands to manage player balances
   - Monitor economy with `/economyadmin info`
   - Reload config with `/economyadmin reload`

## Database Setup

### SQLite (Default)
No additional setup required. Database file is created automatically.

### MySQL
```yaml
database:
  type: MYSQL
  mysql:
    host: "localhost"
    port: 3306
    database: "shoutspire_economy"
    username: "your_username"
    password: "your_password"
```

## API Usage

### Vault Integration
The plugin automatically registers with Vault if available:

```java
Economy economy = getServer().getServicesManager().getRegistration(Economy.class).getProvider();
double balance = economy.getBalance(player);
```

### Direct API
```java
ShoutSpireEconomy plugin = (ShoutSpireEconomy) getServer().getPluginManager().getPlugin("ShoutSpireEconomy");
EconomyManager economyManager = plugin.getEconomyManager();
double balance = economyManager.getBalance(player);
```

## Building from Source

1. Clone the repository
2. Run `./gradlew build`
3. JAR file will be in `build/libs/`

## Support

For issues, feature requests, or questions:
- Create an issue on GitHub
- Join our Discord server
- Check the wiki for detailed documentation

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Credits

- Built for ShoutSpire Medieval Fantasy Server
- Uses Paper API for modern Minecraft features
- Vault integration for economy compatibility
- bStats for anonymous usage statistics
