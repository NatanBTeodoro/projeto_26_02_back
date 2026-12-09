import bcrypt
print(bcrypt.hashpw(b"Operacao123!", bcrypt.gensalt(rounds=12)).decode())
